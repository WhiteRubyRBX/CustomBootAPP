package com.whiteruby.customboot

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

import android.content.Context
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class PendingFrameSet(
    val workDir: File,
    val frames: List<ExtractedFrame>,
    val info: MediaInfo
) {
    val totalBytes: Long get() = Math.multiplyExact(frames.sumOf { it.size }, info.loopCount.toLong())
}

object MrcGenerator {
    internal suspend fun extractFrames(
        context: Context,
        uri: Uri,
        cacheDir: File,
        info: MediaInfo,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        onStage: (String) -> Unit = {}
    ): PendingFrameSet {
        require(info.frameCount > 0 && info.outputFrameCount > 0 && info.folderCount > 0) {
            "A mídia não contém quadros válidos."
        }
        val work = File(cacheDir, "mrc-work-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            onStage("Criando os frames da mídia")
            val frames = FfmpegFrameExtractor.extract(context, uri, work, info, onProgress, onStage)
            currentCoroutineContext().ensureActive()
            return PendingFrameSet(work, frames, info)
        } catch (error: Exception) {
            work.deleteRecursively()
            throw error
        }
    }

    internal suspend fun buildMrc(
        outputDir: File,
        pending: PendingFrameSet,
        optimize: Boolean,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        onStage: (String) -> Unit = {}
    ): File {
        val info = pending.info
        val sourceFrames = pending.frames
        val frames = try {
            if (optimize && info.isMp4) {
                onStage("Otimizando JPEGs para reduzir o tamanho")
                FfmpegFrameExtractor.optimizeJpegFrames(pending.workDir, sourceFrames, onProgress)
            } else sourceFrames
        } catch (error: Exception) {
            throw IllegalStateException("Não foi possível otimizar os frames: ${error.message}", error)
        }
        val outputFrames = List(info.outputFrameCount) { index -> frames[index % frames.size] }
        outputDir.mkdirs()
        val output = File(outputDir, "CustomBoot-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}.mrc")
        val temporary = File(output.parentFile, output.name + ".tmp")
        try {
            onStage("Organizando quadros nas pastas part0, part1…")
            val desc = buildString {
                append("${info.width} ${info.height} ${info.outputFps}\n")
                repeat(info.folderCount) { append("c 1 0 part$it\n") }
            }.toByteArray(Charsets.UTF_8)
            onStage("Montando o arquivo .mrc")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temporary), 256 * 1024)).use { zip ->
                putStoredBytes(zip, "desc.txt", desc)
                for (part in 0 until info.folderCount) {
                    currentCoroutineContext().ensureActive()
                    putStoredBytes(zip, "part$part/", ByteArray(0))
                    val first = part * info.conversionSettings.framesPerFolder
                    val last = minOf(first + info.conversionSettings.framesPerFolder, info.outputFrameCount)
                    for (index in first until last) {
                        currentCoroutineContext().ensureActive()
                        putStoredFile(
                            zip,
                            "part$part/1_${index.toString().padStart(5, '0')}.${info.frameExtension}",
                            outputFrames[index]
                        )
                        if ((index + 1) % 4 == 0 || index + 1 == info.outputFrameCount) {
                            onProgress(index + 1, info.outputFrameCount)
                        }
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            onStage("Validando estrutura, pastas e quadros do .mrc")
            validate(temporary, info.outputFrameCount, info.folderCount, info.conversionSettings.framesPerFolder, info.frameExtension)
            currentCoroutineContext().ensureActive()
            onStage("Finalizando o arquivo .mrc")
            check(temporary.renameTo(output)) { "Não foi possível finalizar o arquivo .mrc." }
            return output
        } finally {
            temporary.delete()
            pending.workDir.deleteRecursively()
        }
    }

    suspend fun generate(
        context: Context,
        uri: Uri,
        cacheDir: File,
        outputDir: File,
        info: MediaInfo,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        onStage: (String) -> Unit = {}
    ): File {
        val pending = extractFrames(context, uri, cacheDir, info, onProgress, onStage)
        return buildMrc(outputDir, pending, false, onProgress, onStage)
    }

    private suspend fun putStoredFile(zip: ZipOutputStream, name: String, artifact: ExtractedFrame) {
        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = artifact.size
            compressedSize = artifact.size
            crc = artifact.crc32
        }
        zip.putNextEntry(entry)
        artifact.file.inputStream().buffered(256 * 1024).use { input ->
            val buffer = ByteArray(256 * 1024)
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

    private suspend fun validate(file: File, expectedFrames: Int, expectedParts: Int, framesPerFolder: Int, expectedExtension: String) {
        ZipFile(file).use { zip ->
            val descEntry = checkNotNull(zip.getEntry("desc.txt")) { "desc.txt ausente no arquivo final." }
            require(descEntry.size in 1..4096) { "Tamanho inválido de desc.txt." }
            val desc = zip.getInputStream(descEntry).bufferedReader().use { it.readLines() }
            require(desc.size == expectedParts + 1 &&
                desc.drop(1).mapIndexed { index, line -> line == "c 1 0 part$index" }.all { it }) {
                "desc.txt não corresponde às pastas geradas."
            }
            var total = 0
            for (part in 0 until expectedParts) {
                currentCoroutineContext().ensureActive()
                val directory = checkNotNull(zip.getEntry("part$part/")) { "Pasta part$part ausente." }
                require(directory.isDirectory) { "Entrada de pasta inválida: part$part/." }
                val first = part * framesPerFolder
                val last = minOf(first + framesPerFolder, expectedFrames)
                for (index in first until last) {
                    val name = "part$part/1_${index.toString().padStart(5, '0')}.$expectedExtension"
                    val entry = checkNotNull(zip.getEntry(name)) { "Quadro ausente: $name" }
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
