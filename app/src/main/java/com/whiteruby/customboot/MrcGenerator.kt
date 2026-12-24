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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object MrcGenerator {
    private data class FrameArtifact(val file: File, val size: Long, val crc32: Long)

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
        val frameArtifacts = arrayOfNulls<FrameArtifact>(info.frameCount)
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

            if (movie != null) {
                for ((index, timestamp) in info.frameTimestampsMs.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    val bitmap = Bitmap.createBitmap(info.width, info.height, Bitmap.Config.ARGB_8888)
                    movie.setTime(timestamp.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
                    movie.draw(Canvas(bitmap), 0f, 0f)
                    frameArtifacts[index] = writeFrame(bitmap, info, framesDir, index)
                    onProgress(index + 1, info.frameCount)
                }
            } else if (android.os.Build.VERSION.SDK_INT >= 28) {
                val selected = info.frameIndices.withIndex().associate { it.value to it.index }
                val sourceCount = info.sourceFrameCount.coerceAtLeast(info.frameIndices.maxOrNull()?.plus(1) ?: 0)
                val batchSize = 4
                var completed = 0
                for (start in 0 until sourceCount step batchSize) {
                    currentCoroutineContext().ensureActive()
                    val count = minOf(batchSize, sourceCount - start)
                    val batch = runCatching { retriever!!.getFramesAtIndex(start, count) }.getOrNull()
                    val writtenInBatch = mutableSetOf<Int>()
                    batch?.forEachIndexed { offset, bitmap ->
                        val sourceIndex = start + offset
                        val outputIndex = selected[sourceIndex]
                        if (outputIndex != null) {
                            frameArtifacts[outputIndex] = writeFrame(bitmap, info, framesDir, outputIndex)
                            writtenInBatch.add(sourceIndex)
                            completed++
                            onProgress(completed, info.frameCount)
                        } else bitmap.recycle()
                    }
                    for (sourceIndex in start until start + count) {
                        val outputIndex = selected[sourceIndex] ?: continue
                        if (sourceIndex in writtenInBatch) continue
                        currentCoroutineContext().ensureActive()
                        val timestamp = info.frameTimestampsMs[outputIndex]
                        val bitmap = retriever!!.getFrameAtTime(
                            timestamp * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
                        ) ?: error("Falha ao decodificar o quadro ${outputIndex + 1}.")
                        frameArtifacts[outputIndex] = writeFrame(bitmap, info, framesDir, outputIndex)
                        completed++
                        onProgress(completed, info.frameCount)
                    }
                }
                check(completed == info.frameCount) {
                    "A decodificação retornou $completed de ${info.frameCount} quadros."
                }
            } else {
                for ((index, timestamp) in info.frameTimestampsMs.withIndex()) {
                    currentCoroutineContext().ensureActive()
                    val bitmap = retriever!!.getFrameAtTime(
                        timestamp * 1000L, MediaMetadataRetriever.OPTION_CLOSEST
                    ) ?: error("Falha ao decodificar o quadro ${index + 1}.")
                    frameArtifacts[index] = writeFrame(bitmap, info, framesDir, index)
                    onProgress(index + 1, info.frameCount)
                }
            }
            check(frameArtifacts.all { it != null }) {
                "A extração terminou com quadros ausentes."
            }
            retriever?.release()
            retriever = null

            val desc = buildString {
                append("${info.width} ${info.height} ${info.outputFps}\n")
                repeat(info.folderCount) { append("c 1 0 part$it\n") }
            }.toByteArray(Charsets.UTF_8)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(temporary), 128 * 1024)).use { zip ->
                putStoredBytes(zip, "desc.txt", desc)
                for (part in 0 until info.folderCount) {
                    currentCoroutineContext().ensureActive()
                    putStoredBytes(zip, "part$part/", ByteArray(0))
                    val first = part * 52
                    val last = minOf(first + 52, info.frameCount)
                    for (index in first until last) {
                        currentCoroutineContext().ensureActive()
                        val artifact = checkNotNull(frameArtifacts[index])
                        putStoredFile(
                            zip,
                            "part$part/1_${index.toString().padStart(5, '0')}.png",
                            artifact
                        )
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

    private suspend fun writeFrame(bitmap: Bitmap, info: MediaInfo, framesDir: File, index: Int): FrameArtifact {
        try {
            val normalized = normalize(bitmap, info.width, info.height, preserveAlpha = info.isGif)
            try {
                val frameFile = File(framesDir, "frame_%05d.png".format(index))
                val crc = CRC32()
                java.io.BufferedOutputStream(FileOutputStream(frameFile), 128 * 1024).use { buffered ->
                    java.util.zip.CheckedOutputStream(buffered, crc).use { checked ->
                        check(normalized.compress(Bitmap.CompressFormat.PNG, 100, checked)) {
                            "Falha ao codificar PNG ${index + 1}."
                        }
                    }
                }
                return FrameArtifact(frameFile, frameFile.length(), crc.value)
            } finally {
                if (normalized !== bitmap) normalized.recycle()
            }
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * PNG files are already internally compressed. STORED avoids spending CPU
     * deflating them again. CRC and size are calculated before writing because
     * the ZIP format requires them in the local header for STORED entries.
     */
    private suspend fun putStoredFile(zip: ZipOutputStream, name: String, artifact: FrameArtifact) {
        val file = artifact.file
        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = artifact.size
            compressedSize = artifact.size
            crc = artifact.crc32
        }
        zip.putNextEntry(entry)
        FileInputStream(file).use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                zip.write(buffer, 0, count)
            }
        }
        zip.closeEntry()
    }

    private suspend fun putStoredBytes(zip: ZipOutputStream, name: String, bytes: ByteArray) {
        val crc = CRC32().apply { update(bytes) }
        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            this.crc = crc.value
        }
        zip.putNextEntry(entry)
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun normalize(source: Bitmap, width: Int, height: Int, preserveAlpha: Boolean): Bitmap {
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
            if (!preserveAlpha) drawColor(android.graphics.Color.BLACK)
            drawBitmap(source, null, android.graphics.RectF(left, top, left + w, top + h), paint)
        }
        return output
    }

    /**
     * Validate ZIP structure and expected paths without inflating every PNG a
     * second time. Entry metadata and the desc file are checked after writing.
     */
    private suspend fun validate(file: File, expectedFrames: Int, expectedParts: Int) {
        ZipFile(file).use { zip ->
            val descEntry = checkNotNull(zip.getEntry("desc.txt")) {
                "desc.txt ausente no arquivo final."
            }
            require(descEntry.size in 1..4096) { "Tamanho inválido de desc.txt." }
            val desc = zip.getInputStream(descEntry).bufferedReader().use { it.readLines() }
            require(
                desc.size == expectedParts + 1 &&
                    desc.drop(1).mapIndexed { index, line -> line == "c 1 0 part$index" }.all { it }
            ) { "desc.txt não corresponde às pastas geradas." }

            var total = 0
            for (part in 0 until expectedParts) {
                currentCoroutineContext().ensureActive()
                val directory = checkNotNull(zip.getEntry("part$part/")) {
                    "Pasta part$part ausente no arquivo final."
                }
                require(directory.isDirectory) { "Entrada de pasta inválida: part$part/." }
                val first = part * 52
                val last = minOf(first + 52, expectedFrames)
                for (index in first until last) {
                    val name = "part$part/1_${index.toString().padStart(5, '0')}.png"
                    val entry = checkNotNull(zip.getEntry(name)) {
                        "Quadro ausente no arquivo final: $name"
                    }
                    require(!entry.isDirectory && entry.method == ZipEntry.STORED && entry.size > 0) {
                        "Entrada inválida no arquivo final: $name"
                    }
                    total++
                }
            }
            require(total == expectedFrames) { "Validação falhou: $total/$expectedFrames quadros." }
            require(zip.entries().asSequence().count() == expectedFrames + expectedParts + 1) {
                "O arquivo contém entradas inesperadas."
            }
        }
    }
}
