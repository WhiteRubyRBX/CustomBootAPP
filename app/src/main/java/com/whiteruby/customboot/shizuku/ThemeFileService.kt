package com.whiteruby.customboot.shizuku

import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.security.MessageDigest
import java.util.UUID

class ThemeFileService : IThemeFileService.Stub() {
    override fun listBootAnimations(): MutableList<String> {
        val found = linkedSetOf<String>()
        val report = mutableListOf<String>()
        for (directory in candidateDirectories()) {
            val (names, method) = enumerateMrcNames(directory)
            found += names
            report += "${directory.absolutePath}: $method"
        }
        if (found.isEmpty()) {
            throw IllegalStateException(
                "Nenhum .mrc foi encontrado. UID Shizuku: ${Os.getuid()}. " +
                    "Diagnóstico: ${report.joinToString(" | ")}. Verifique o acesso do serviço ao diretório."
            )
        }
        return found.sortedBy { it.lowercase() }.toMutableList()
    }

    override fun getBootAnimationDiagnostics(): String = buildString {
        append("UID do serviço Shizuku: ").append(Os.getuid()).append("\n")
        append("Diretório esperado: ").append(EXPECTED_DIRECTORY).append("\n")
        for (directory in candidateDirectories()) {
            val exists = runCatching { directory.exists() }.getOrDefault(false)
            val isDirectory = runCatching { directory.isDirectory }.getOrDefault(false)
            val canRead = runCatching { directory.canRead() }.getOrDefault(false)
            val (names, method) = enumerateMrcNames(directory)
            append(if (names.isNotEmpty()) "✓ " else "• ").append(directory.absolutePath)
                .append(" | existe=").append(exists)
                .append(" | diretório=").append(isDirectory)
                .append(" | canRead=").append(canRead)
                .append(" | .mrc=").append(names.size)
                .append(" | método=").append(method)
                .append("\n")
            names.take(3).forEach { append("   ↳ ").append(it).append("\n") }
        }
    }.trim()

    /*
     * O Android pode impedir que File.list() leia pastas em Android/data.
     * Por isso, tenta listar os arquivos novamente usando o comando toybox ls.
     */
    private fun enumerateMrcNames(directory: File): Pair<List<String>, String> {
        val javaNames = runCatching { directory.list()?.toList() }
            .getOrNull()
            .orEmpty()
            .filter { it.endsWith(".mrc", ignoreCase = true) }
            .distinct()
        if (javaNames.isNotEmpty()) return javaNames to "File.list"

        val shell = runCatching {
            val process = ProcessBuilder("/system/bin/ls", "-1A", directory.absolutePath)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exit = process.waitFor()
            if (exit == 0) {
                output.lineSequence()
                    .map(String::trim)
                    .filter { it.endsWith(".mrc", ignoreCase = true) && '/' !in it }
                    .distinct()
                    .toList() to "toybox ls (exit=0)"
            } else {
                emptyList<String>() to "toybox ls (exit=$exit): ${output.trim().take(160)}"
            }
        }.getOrElse {
            emptyList<String>() to "toybox ls falhou: ${it.javaClass.simpleName}: ${it.message}"
        }
        if (shell.first.isNotEmpty()) return shell
        val state = "exists=${directory.exists()}, dir=${directory.isDirectory}, canRead=${directory.canRead()}"
        return emptyList<String>() to "${shell.second}; $state"
    }

    @Synchronized
    override fun replaceBootAnimation(
        targetName: String,
        generatedPath: String,
        createBackup: Boolean
    ): String {
        require(targetName.matches(Regex("[A-Za-z0-9._-]+\\.mrc", RegexOption.IGNORE_CASE))) {
            "Nome de arquivo inválido."
        }
        val target = candidateDirectories().asSequence()
            .map { File(it, targetName) }
            .firstOrNull { runCatching { it.isFile }.getOrDefault(false) }
            ?.canonicalFile
            ?: throw IllegalStateException("O arquivo $targetName não foi encontrado. Atualize a lista.")
        val directory = target.parentFile
            ?: throw IllegalStateException("Não foi possível determinar a pasta da animação.")
        val generated = File(generatedPath).canonicalFile
        require(generated.isFile && generated.length() > 0L) { "O .mrc personalizado não foi encontrado." }
        validateMrc(generated)

        /*
         * Guarda uma cópia temporária do arquivo original antes da substituição.
         * Ela permite restaurar o arquivo se a instalação falhar, mesmo sem backup permanente.
         */
        val backup = if (createBackup) {
            val backupDirectory = File(BACKUP_DIRECTORY)
            if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
                throw IllegalStateException("Não foi possível criar a pasta de backup.")
            }
            File(backupDirectory, "${System.currentTimeMillis()}_${UUID.randomUUID()}_${target.name}")
        } else {
            File(directory, ".${target.name}.${UUID.randomUUID()}.rollback")
        }
        val originalHash = sha256(target)
        copyAndSync(target, backup)
        if (!backup.isFile || backup.length() != target.length() || sha256(backup) != originalHash) {
            backup.delete()
            throw IllegalStateException("A cópia de segurança não passou na verificação SHA-256. O original foi mantido.")
        }

        var preserveRollback = false
        val generatedHash = sha256(generated)
        val temporary = File(directory, ".${target.name}.${UUID.randomUUID()}.tmp")
        try {
            copyAndSync(generated, temporary)
            validateMrc(temporary)
            require(sha256(temporary) == generatedHash) {
                "A cópia temporária não corresponde ao arquivo gerado. O original foi mantido."
            }
            try {
                Os.rename(temporary.absolutePath, target.absolutePath)
            } catch (error: Throwable) {
                throw IllegalStateException("Não foi possível substituir atomicamente. Original preservado.", error)
            }
            if (!target.isFile || sha256(target) != generatedHash) {
                val restore = File(directory, ".${target.name}.restore.${UUID.randomUUID()}")
                try {
                    copyAndSync(backup, restore)
                    Os.rename(restore.absolutePath, target.absolutePath)
                } catch (restoreError: Throwable) {
                    preserveRollback = true
                    throw IllegalStateException(
                        "A verificação falhou e a restauração também. Cópia de segurança preservada em: ${backup.absolutePath}",
                        restoreError
                    )
                } finally {
                    restore.delete()
                }
                throw IllegalStateException("A verificação final falhou. Original restaurado.")
            }
            return if (createBackup) backup.absolutePath else ""
        } finally {
            temporary.delete()
            if (!createBackup && !preserveRollback) backup.delete()
        }
    }

    private fun candidateDirectories(): List<File> = DIRECTORY_CANDIDATES.map(::File)

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(1024 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun copyAndSync(source: File, destination: File) {
        FileInputStream(source).use { input ->
            FileOutputStream(destination, false).use { output ->
                input.copyTo(output, 1024 * 1024)
                output.fd.sync()
            }
        }
    }

    private fun validateMrc(file: File) {
        ZipFile(file).use { zip ->
            val entries = zip.entries().asSequence().toList()
            val names = entries.map { it.name }
            val desc = checkNotNull(zip.getEntry("desc.txt")) {
                "O arquivo não contém desc.txt."
            }
            require(desc.size in 1..4096) { "O desc.txt tem tamanho inválido." }
            require(names.distinct().size == names.size) { "O arquivo contém entradas ZIP duplicadas." }

            val partDirectoryPattern = Regex("part[0-9]+/")
            /*
             * Aceita quadros PNG e JPEG dentro das pastas MRC.
             * Bloqueia outros caminhos e arquivos que não pertencem ao formato esperado.
             */
            val framePattern = Regex("part[0-9]+/1_[0-9]{5}\\.(png|jpg)")
            require(names.all { it == "desc.txt" || partDirectoryPattern.matches(it) || framePattern.matches(it) }) {
                "O arquivo contém caminhos ou entradas ZIP não permitidos."
            }

            val frameEntries = entries.filter { framePattern.matches(it.name) }
            require(frameEntries.isNotEmpty()) { "O arquivo não contém quadros PNG ou JPEG." }
            val frameExtensions = frameEntries.map { it.name.substringAfterLast('.').lowercase() }.distinct()
            require(frameExtensions.size == 1) { "O arquivo mistura quadros PNG e JPEG." }
            require(frameEntries.all { !it.isDirectory && it.method == ZipEntry.STORED && it.size > 0L }) {
                "Os quadros PNG/JPEG precisam ser entradas STORED válidas."
            }

            val lines = zip.getInputStream(desc).bufferedReader().use { it.readLines() }
            val header = lines.firstOrNull()?.trim()?.split(Regex("\\s+"))
                ?.mapNotNull(String::toIntOrNull).orEmpty()
            require(
                header.size == 3 &&
                    header[0] in 1..8192 &&
                    header[1] in 1..8192 &&
                    header[2] in 1..30
            ) { "O cabeçalho do desc.txt deve conter largura, altura e FPS válidos." }

            val partLines = lines.drop(1)
            require(partLines.isNotEmpty() && partLines.indices.all { index ->
                partLines[index] == "c 1 0 part$index"
            }) { "As pastas partN do desc.txt não estão em sequência." }

            val expectedDirectories = partLines.indices.map { "part$it/" }.toSet()
            val actualDirectories = names.filter(partDirectoryPattern::matches).toSet()
            require(actualDirectories == expectedDirectories) {
                "As pastas do ZIP não correspondem ao desc.txt."
            }

            val framesByPart = frameEntries.groupBy { it.name.substringBefore('/') }
            require(framesByPart.keys.all { "$it/" in expectedDirectories }) {
                "Há quadros associados a uma pasta partN não declarada."
            }
            for (partIndex in partLines.indices) {
                val partName = "part$partIndex"
                val frames = framesByPart[partName].orEmpty().map { it.name }.sorted()
                require(frames.size in 1..52) {
                    "A pasta $partName deve conter entre 1 e 52 quadros."
                }
                val firstFrameIndex = partIndex * 52
                val extension = frameExtensions.single()
                require(frames.indices.all { offset ->
                    frames[offset] == "$partName/1_${(firstFrameIndex + offset).toString().padStart(5, '0')}.$extension"
                }) { "A numeração dos quadros em $partName está inválida." }
            }
            require(entries.size == 1 + actualDirectories.size + frameEntries.size) {
                "O arquivo contém entradas inesperadas."
            }
        }
    }
    override fun destroy() { System.exit(0) }

    companion object {
        private const val EXPECTED_DIRECTORY =
            "/storage/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation"
        private val DIRECTORY_CANDIDATES = listOf(
            EXPECTED_DIRECTORY,
            "/data/media/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/user/0/primary/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/user/0/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/runtime/default/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/sdcard/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation"
        )
        private const val BACKUP_DIRECTORY = "/storage/emulated/0/CustomBoot/Backups"
    }
}
