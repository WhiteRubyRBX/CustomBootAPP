package com.whiteruby.customboot.shizuku

import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipFile
import java.security.MessageDigest

class ThemeFileService : IThemeFileService.Stub() {
    override fun listBootAnimations(): MutableList<String> {
        val found = linkedMapOf<String, File>()
        var scannedDirectories = 0
        for (directory in candidateDirectories()) {
            if (!directory.isDirectory || !directory.canRead()) continue
            val files = directory.listFiles() ?: continue
            scannedDirectories++
            files.filter { it.isFile && it.name.endsWith(".mrc", ignoreCase = true) }
                .forEach { found.putIfAbsent(it.name, it) }
        }
        if (scannedDirectories == 0) throw IllegalStateException(
            "Nenhum caminho da pasta de boot animation está acessível pelo serviço Shizuku. UID do serviço: ${Os.getuid()}. Verifique se o Shizuku foi iniciado com root."
        )
        return found.keys.sortedBy { it.lowercase() }.toMutableList()
    }

    override fun getBootAnimationDiagnostics(): String = buildString {
        append("UID do serviço Shizuku: ").append(Os.getuid()).append("\n")
        for (directory in candidateDirectories()) {
            val exists = directory.exists()
            val isDirectory = directory.isDirectory
            val canRead = directory.canRead()
            val files = if (isDirectory && canRead) directory.listFiles() else null
            val count = files?.count { it.isFile && it.name.endsWith(".mrc", true) }
            append(if (count != null) "✓ " else "• ").append(directory.absolutePath)
                .append(" | existe=").append(exists)
                .append(" | diretório=").append(isDirectory)
                .append(" | leitura=").append(canRead)
                .append(" | .mrc=").append(count?.toString() ?: "indisponível")
                .append("\n")
        }
    }.trim()

    override fun replaceBootAnimation(targetName: String, generatedPath: String): String {
        require(targetName.matches(Regex("[A-Za-z0-9._-]+\\.mrc", RegexOption.IGNORE_CASE))) {
            "Nome de arquivo inválido."
        }
        val target = candidateDirectories().asSequence()
            .map { File(it, targetName) }.firstOrNull { it.isFile }?.canonicalFile
            ?: throw IllegalStateException("O arquivo $targetName não foi encontrado nos caminhos verificados. Atualize a lista.")
        val directory = target.parentFile ?: throw IllegalStateException("Não foi possível determinar a pasta da animação.")
        val generated = File(generatedPath).canonicalFile
        require(generated.isFile && generated.length() > 0L) { "O .mrc personalizado não foi encontrado." }
        validateMrc(generated)
        val backupDirectory = File(BACKUP_DIRECTORY)
        if (!backupDirectory.exists() && !backupDirectory.mkdirs()) throw IllegalStateException("Não foi possível criar a pasta de backup.")
        val backup = File(backupDirectory, "${System.currentTimeMillis()}_${target.name}")
        val originalHash = sha256(target)
        copyAndSync(target, backup)
        if (!backup.isFile || backup.length() != target.length() || sha256(backup) != originalHash) {
            backup.delete()
            throw IllegalStateException("O backup não passou na verificação SHA-256. O original foi mantido.")
        }
        val generatedHash = sha256(generated)
        val temporary = File(directory, ".${target.name}.${System.currentTimeMillis()}.tmp")
        try {
            copyAndSync(generated, temporary)
            validateMrc(temporary)
            require(sha256(temporary) == generatedHash) {
                "A cópia temporária não corresponde ao arquivo gerado. O original foi mantido."
            }
            try {
                // Both files are in the same directory/filesystem. POSIX rename replaces
                // the destination atomically; never delete the original as a fallback.
                Os.rename(temporary.absolutePath, target.absolutePath)
            } catch (error: Throwable) {
                throw IllegalStateException(
                    "Não foi possível substituir o arquivo de forma atômica. O original foi preservado. Backup: ${backup.absolutePath}",
                    error
                )
            }
            if (!target.isFile || sha256(target) != generatedHash) {
                val restore = File(directory, ".${target.name}.restore.${System.currentTimeMillis()}")
                try {
                    copyAndSync(backup, restore)
                    Os.rename(restore.absolutePath, target.absolutePath)
                } catch (restoreError: Throwable) {
                    throw IllegalStateException(
                        "A verificação final falhou e a restauração automática também falhou. Backup disponível em: ${backup.absolutePath}",
                        restoreError
                    )
                } finally {
                    restore.delete()
                }
                throw IllegalStateException(
                    "A verificação final falhou. O arquivo original foi restaurado. Backup: ${backup.absolutePath}"
                )
            }
            return backup.absolutePath
        } finally { temporary.delete() }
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
        FileInputStream(source).use { input -> FileOutputStream(destination, false).use { output -> input.copyTo(output, 1024 * 1024); output.fd.sync() } }
    }

    private fun validateMrc(file: File) {
        ZipFile(file).use { zip ->
            require(zip.getEntry("desc.txt") != null) { "O arquivo não contém desc.txt." }
            require(zip.entries().asSequence().any { it.name.endsWith(".png", true) }) { "O arquivo não contém quadros PNG." }
        }
    }

    override fun destroy() { System.exit(0) }

    companion object {
        private val DIRECTORY_CANDIDATES = listOf(
            "/storage/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/data/media/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/user/0/primary/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/user/0/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/mnt/runtime/default/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/sdcard/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation"
        )
        private const val BACKUP_DIRECTORY = "/storage/emulated/0/CustomBoot/Backups"
    }
}