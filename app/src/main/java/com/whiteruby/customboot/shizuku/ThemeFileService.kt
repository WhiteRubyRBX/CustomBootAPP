package com.whiteruby.customboot.shizuku

import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipFile

class ThemeFileService : IThemeFileService.Stub() {
    override fun listBootAnimations(): MutableList<String> {
        val found = linkedMapOf<String, File>()
        val readableDirectories = mutableListOf<File>()
        for (directory in candidateDirectories()) {
            if (!directory.isDirectory || !directory.canRead()) continue
            readableDirectories += directory
            val files = directory.listFiles() ?: throw IllegalStateException(
                "A pasta existe, mas o Android não permitiu listar seu conteúdo: ${directory.absolutePath}"
            )
            files.filter { it.isFile && it.name.endsWith(".mrc", ignoreCase = true) }
                .forEach { found.putIfAbsent(it.name, it) }
        }
        if (readableDirectories.isEmpty()) throw IllegalStateException(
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
        copyAndSync(target, backup)
        if (!backup.isFile || backup.length() != target.length()) { backup.delete(); throw IllegalStateException("O backup não foi validado. O original foi mantido.") }
        val temporary = File(directory, ".${target.name}.${System.currentTimeMillis()}.tmp")
        try {
            copyAndSync(generated, temporary)
            validateMrc(temporary)
            try { Os.rename(temporary.absolutePath, target.absolutePath) }
            catch (_: Throwable) {
                if (target.exists() && !target.delete()) throw IllegalStateException("Não foi possível remover o original após o backup.")
                if (!temporary.renameTo(target)) throw IllegalStateException("Falha ao mover o novo .mrc para o destino.")
            }
            require(target.isFile && target.length() == generated.length()) { "A substituição não passou na verificação final. Backup: ${backup.absolutePath}" }
            return backup.absolutePath
        } finally { temporary.delete() }
    }

    private fun candidateDirectories(): List<File> = DIRECTORY_CANDIDATES.map(::File)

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
            "/mnt/runtime/default/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation",
            "/sdcard/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation"
        )
        private const val BACKUP_DIRECTORY = "/storage/emulated/0/CustomBoot/Backups"
    }
}