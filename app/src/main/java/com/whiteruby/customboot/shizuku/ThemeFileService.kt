package com.whiteruby.customboot.shizuku

import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipFile

class ThemeFileService : IThemeFileService.Stub() {
    override fun listBootAnimations(): MutableList<String> {
        val directory = File(THEME_DIRECTORY)
        if (!directory.isDirectory) {
            throw IllegalStateException("Pasta de boot animations do Theme Manager não encontrada.")
        }
        return directory.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".mrc", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            ?.map { it.name }
            ?.toMutableList() ?: mutableListOf()
    }

    override fun replaceBootAnimation(targetName: String, generatedPath: String): String {
        require(targetName.matches(Regex("[A-Za-z0-9._-]+\\.mrc", RegexOption.IGNORE_CASE))) {
            "Nome de arquivo inválido."
        }
        val directory = File(THEME_DIRECTORY).canonicalFile
        val target = File(directory, targetName).canonicalFile
        require(target.parentFile == directory && target.isFile) { "A animação original não existe mais." }

        val generated = File(generatedPath).canonicalFile
        require(generated.isFile && generated.length() > 0L) { "O .mrc personalizado não foi encontrado." }
        validateMrc(generated)

        val backupDirectory = File(BACKUP_DIRECTORY)
        if (!backupDirectory.exists() && !backupDirectory.mkdirs()) {
            throw IllegalStateException("Não foi possível criar a pasta de backup.")
        }
        val backup = File(backupDirectory, "${System.currentTimeMillis()}_${target.name}")
        copyAndSync(target, backup)
        if (!backup.isFile || backup.length() != target.length()) {
            backup.delete()
            throw IllegalStateException("O backup não foi validado. O original foi mantido.")
        }

        val temporary = File(directory, ".${target.name}.${System.currentTimeMillis()}.tmp")
        try {
            copyAndSync(generated, temporary)
            validateMrc(temporary)
            try {
                Os.rename(temporary.absolutePath, target.absolutePath)
            } catch (_: Throwable) {
                if (target.exists() && !target.delete()) {
                    throw IllegalStateException("Não foi possível remover o original após o backup.")
                }
                if (!temporary.renameTo(target)) {
                    throw IllegalStateException("Falha ao mover o novo .mrc para o destino.")
                }
            }
            require(target.isFile && target.length() == generated.length()) {
                "A substituição não passou na verificação final. Backup: ${backup.absolutePath}"
            }
            return backup.absolutePath
        } finally {
            temporary.delete()
        }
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
            require(zip.getEntry("desc.txt") != null) { "O arquivo não contém desc.txt." }
            require(zip.entries().asSequence().any { it.name.endsWith(".png", true) }) {
                "O arquivo não contém quadros PNG."
            }
        }
    }

    override fun destroy() {
        System.exit(0)
    }

    companion object {
        private const val THEME_DIRECTORY = "/storage/emulated/0/Android/data/com.android.thememanager/files/MIUI/theme/.data/content/bootanimation"
        private const val BACKUP_DIRECTORY = "/storage/emulated/0/CustomBoot/Backups"
    }
}