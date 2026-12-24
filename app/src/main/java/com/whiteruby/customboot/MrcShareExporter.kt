package com.whiteruby.customboot

import com.whiteruby.customboot.model.AuthPage
import com.whiteruby.customboot.model.ExamplePost
import com.whiteruby.customboot.model.Step
import com.whiteruby.customboot.model.Tab
import com.whiteruby.customboot.ui.theme.Brand
import com.whiteruby.customboot.ui.theme.Lavender
import com.whiteruby.customboot.ui.theme.LavenderSoft
import com.whiteruby.customboot.ui.theme.Mint
import com.whiteruby.customboot.ui.theme.Orange
import com.whiteruby.customboot.ui.theme.CanvasLight
import com.whiteruby.customboot.ui.theme.CanvasDark
import com.whiteruby.customboot.ui.theme.SurfaceDark
import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object MrcShareExporter {
    suspend fun createShareCopy(context: Context, source: File): Uri = withContext(Dispatchers.IO) {
        require(source.isFile && source.length() > 0L) { "O arquivo .mrc gerado não existe ou está vazio." }
        val displayName = "CustomBoot-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}.mrc"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CustomBoot")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("O Android não conseguiu criar a cópia em Download/CustomBoot.")
            try {
                val output = resolver.openOutputStream(uri, "w")
                    ?: error("Não foi possível abrir o arquivo de exportação.")
                val copiedBytes = FileInputStream(source).use { input -> output.use { input.copyTo(it, 1024 * 1024) } }
                check(copiedBytes == source.length()) { "A cópia exportada ficou incompleta." }
                val published = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                check(resolver.update(uri, published, null, null) == 1) {
                    "A cópia foi criada, mas não pôde ser publicada em Downloads."
                }
                uri
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
        } else {
            val directory = File(context.cacheDir, "shared-mrc").apply {
                if (!exists() && !mkdirs()) error("Não foi possível criar a pasta temporária de exportação.")
            }
            val copy = File(directory, displayName)
            FileInputStream(source).use { input ->
                copy.outputStream().buffered(1024 * 1024).use { input.copyTo(it, 1024 * 1024) }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.provider", copy)
        }
    }
}