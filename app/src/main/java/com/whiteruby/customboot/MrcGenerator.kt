package com.whiteruby.customboot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Movie
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object MrcGenerator {
    suspend fun generate(
        context: Context,
        uri: Uri,
        cacheDir: File,
        outputDir: File,
        info: MediaInfo,
        onProgress: (completedFrames: Int, totalFrames: Int) -> Unit = { _, _ -> }
    ): File {
        require(info.frameCount > 0 && info.folderCount > 0) { "A mídia não contém quadros válidos." }
        val work = File(cacheDir, "mrc-work-${UUID.randomUUID()}").apply { mkdirs() }
        val framesDir = File(work, "frames").apply { mkdirs() }
        outputDir.mkdirs()
        val output = File(outputDir, "CustomBoot-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}.mrc")
        val temporary = File(output.parentFile, output.name + ".tmp")
        var retriever: MediaMetadataRetriever? = null
        try {
            val gifBytes = if (info.isGif) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Não foi possível abrir o GIF.")
            } else null
            val movie = gifBytes?.let { Movie.decodeStream(ByteArrayInputStream(it)) }
            require(!info.isGif || movie != null) { "Não foi possível decodificar o GIF." }
            if (!info.isGif) retriever = MediaMetadataRetriever().apply { setDataSource(context, uri) }

            for ((index, timestamp) in info.frameTimestampsMs.withIndex()) {
                currentCoroutineContext().ensureActive()
                val bitmap = if (movie != null) {
                    Bitmap.createBitmap(info.width, info.height, Bitmap.Config.ARGB_8888).also { frame ->
                        movie.setTime(timestamp.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                        movie.draw(Canvas(frame), 0f, 0f)
                    }
                } else {
                    retriever!!.getFrameAtTime(timestamp * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                        ?: error("Falha ao decodificar o quadro ${index + 1}.")
                }
                try {
                    val normalized = normalize(bitmap, info.width, info.height)
                    try {
                        val frameFile = File(framesDir, "frame_%05d.png".format(index))
                        FileOutputStream(frameFile).use { stream ->
                            check(normalized.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                "Falha ao codificar PNG ${index + 1}."
                            }
                        }
                    } finally {
                        if (normalized !== bitmap) normalized.recycle()
                    }
                } finally {
                    bitmap.recycle()
                }
                onProgress(index + 1, info.frameCount)
            }
            retriever?.release()
            retriever = null

            val desc = buildString {
                append("${info.width} ${info.height} ${info.outputFps}\n")
                repeat(info.folderCount) { append("c 1 0 part$it\n") }
            }
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temporary))).use { zip ->
                zip.setLevel(9)
                zip.putNextEntry(ZipEntry("desc.txt"))
                zip.write(desc.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                for (part in 0 until info.folderCount) {
                    currentCoroutineContext().ensureActive()
                    zip.putNextEntry(ZipEntry("part$part/"))
                    zip.closeEntry()
                    val first = part * 52
                    val last = minOf(first + 52, info.frameCount)
                    for (index in first until last) {
                        currentCoroutineContext().ensureActive()
                        val frame = File(framesDir, "frame_%05d.png".format(index))
                        zip.putNextEntry(ZipEntry("part$part/1_${index.toString().padStart(5, '0')}.png"))
                        frame.inputStream().use { input ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                zip.write(buffer, 0, count)
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            validate(temporary, info.frameCount, info.folderCount)
            currentCoroutineContext().ensureActive()
            check(temporary.renameTo(output)) { "Não foi possível finalizar o arquivo .mrc." }
            return output
        } finally {
            retriever?.release()
            temporary.delete()
            work.deleteRecursively()
        }
    }

    private fun normalize(source: Bitmap, width: Int, height: Int): Bitmap {
        if (source.width == width && source.height == height) return source
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val scale = minOf(width.toFloat() / source.width, height.toFloat() / source.height)
        val w = source.width * scale
        val h = source.height * scale
        val left = (width - w) / 2f
        val top = (height - h) / 2f
        val paint = android.graphics.Paint(
            android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG
        )
        Canvas(output).apply {
            drawColor(android.graphics.Color.BLACK)
            drawBitmap(source, null, android.graphics.RectF(left, top, left + w, top + h), paint)
        }
        return output
    }

    private suspend fun validate(file: File, expectedFrames: Int, expectedParts: Int) {
        ZipFile(file).use { zip ->
            require(zip.getEntry("desc.txt") != null) { "desc.txt ausente no arquivo final." }
            var total = 0
            for (part in 0 until expectedParts) {
                currentCoroutineContext().ensureActive()
                val entries = zip.entries().asSequence()
                    .filter { it.name.startsWith("part$part/") && it.name.endsWith(".png") }
                    .count()
                require(entries in 1..52) { "Quantidade inválida de imagens em part$part." }
                total += entries
            }
            require(total == expectedFrames) { "Validação falhou: $total/$expectedFrames quadros." }
            val descEntry = checkNotNull(zip.getEntry("desc.txt"))
            val desc = zip.getInputStream(descEntry).bufferedReader().use { it.readLines() }
            require(
                desc.size == expectedParts + 1 &&
                    desc.drop(1).mapIndexed { index, line -> line == "c 1 0 part$index" }.all { it }
            ) { "desc.txt não corresponde às pastas geradas." }
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                currentCoroutineContext().ensureActive()
                val entry = entries.nextElement()
                if (entry.isDirectory) continue
                zip.getInputStream(entry).use { input ->
                    val buffer = ByteArray(8192)
                    while (input.read(buffer) != -1) currentCoroutineContext().ensureActive()
                }
            }
        }
    }
}
