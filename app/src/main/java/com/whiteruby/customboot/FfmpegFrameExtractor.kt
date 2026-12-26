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
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.FFmpegSession
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.CRC32
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class ExtractedFrame(
    val file: File,
    val size: Long,
    val crc32: Long
)

internal object FfmpegFrameExtractor {
    private const val GIF_SELECT_BATCH_SIZE = 48
    suspend fun extract(
        context: Context,
        uri: Uri,
        workDir: File,
        info: MediaInfo,
        onProgress: (Int, Int) -> Unit,
        onStage: (String) -> Unit
    ): List<ExtractedFrame> {
        val input = File(workDir, "source.media")
        val framesDir = File(workDir, "frames").apply {
            deleteRecursively()
            mkdirs()
        }
        onStage("Copiando a mídia para o armazenamento temporário")
        copyInput(context, uri, input)

        val outputPattern = File(framesDir, "frame_%05d.${info.frameExtension}").absolutePath
        val allFramesSelected = info.frameIndices.size == info.sourceFrameCount &&
            info.frameIndices.indices.all { info.frameIndices[it] == it }
        require(info.frameIndices.isNotEmpty()) { "Nenhum quadro foi selecionado para extração." }

        onStage(if (info.isMp4) "Comprimindo quadros MP4 em JPEG de alta qualidade" else if (info.isGif) "Extraindo quadros GIF em PNG com transparência" else "Extraindo quadros do vídeo em PNG")
        if (info.isGif && !allFramesSelected) {
            /*
             * Divide a extração de GIFs em lotes menores.
             * Isso evita que uma lista grande de quadros esgote a memória do FFmpeg.
             */
            val batches = info.frameIndices.chunked(GIF_SELECT_BATCH_SIZE)
            var completedFrames = 0
            batches.forEachIndexed { batchIndex, indices ->
                currentCoroutineContext().ensureActive()
                val batchDir = File(workDir, "gif_batch_$batchIndex").apply {
                    deleteRecursively()
                    mkdirs()
                }
                val batchPattern = File(batchDir, "frame_%05d.${info.frameExtension}").absolutePath
                val arguments = buildArguments(input, batchPattern, info, indices, false)
                execute(arguments, indices.size) { done, _ ->
                    onProgress(completedFrames + done, info.frameCount)
                }
                val batchFiles = (0 until indices.size).map { index ->
                    File(batchDir, "frame_%05d.${info.frameExtension}".format(index)).also { frame ->
                        check(frame.isFile && frame.length() > 0L) {
                            "FFmpeg não extraiu o quadro ${indices[index]} do GIF."
                        }
                    }
                }
                batchFiles.forEachIndexed { index, file ->
                    val destination = File(framesDir, "frame_%05d.${info.frameExtension}".format(completedFrames + index))
                    check(file.renameTo(destination)) {
                        "Não foi possível organizar os quadros extraídos do GIF."
                    }
                }
                completedFrames += batchFiles.size
                batchDir.deleteRecursively()
                onProgress(completedFrames, info.frameCount)
            }
        } else {
            val arguments = buildArguments(input, outputPattern, info, info.frameIndices, allFramesSelected)
            execute(arguments, info.frameCount, onProgress)
        }

        onStage("Conferindo quantidade e formato dos quadros")
        val files = (0 until info.frameCount).map { index ->
            File(framesDir, "frame_%05d.${info.frameExtension}".format(index)).also { frame ->
                check(frame.isFile && frame.length() > 0L) {
                    "FFmpeg gerou menos quadros que o esperado. Arquivo ausente: ${frame.name}"
                }
            }
        }
        check(framesDir.listFiles()?.count { it.isFile && it.extension.equals(info.frameExtension, true) } == info.frameCount) {
            "A quantidade de quadros gerada pelo FFmpeg não corresponde à análise da mídia."
        }
        if (info.isMp4) validateJpeg(files.first()) else validatePngDimensions(files.first(), info.width, info.height)

        onStage("Calculando CRC32 e verificando integridade dos frames")
        val result = ArrayList<ExtractedFrame>(files.size)
        files.forEachIndexed { index, file ->
            currentCoroutineContext().ensureActive()
            val crc = CRC32()
            BufferedInputStream(FileInputStream(file), 256 * 1024).use { inputStream ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = inputStream.read(buffer)
                    if (read < 0) break
                    crc.update(buffer, 0, read)
                }
            }
            result += ExtractedFrame(file, file.length(), crc.value)
            onProgress(index + 1, info.frameCount)
        }
        input.delete()
        return result
    }

    suspend fun optimizeJpegFrames(
        workDir: File,
        sourceFrames: List<ExtractedFrame>,
        onProgress: (Int, Int) -> Unit
    ): List<ExtractedFrame> {
        require(sourceFrames.isNotEmpty()) { "Não há frames para otimizar." }
        val sourceDir = sourceFrames.first().file.parentFile
            ?: error("Pasta dos frames não encontrada.")
        val outputDir = File(workDir, "optimized_frames").apply {
            deleteRecursively()
            mkdirs()
        }
        val inputPattern = File(sourceDir, "frame_%05d.jpg").absolutePath
        val outputPattern = File(outputDir, "frame_%05d.jpg").absolutePath
        val arguments = listOf(
            "-hide_banner", "-loglevel", "error", "-y",
            "-threads", "0",
            "-framerate", "30", "-start_number", "0",
            "-i", inputPattern,
            "-frames:v", sourceFrames.size.toString(),
            "-q:v", "5",
            "-pix_fmt", "yuvj444p",
            "-threads", "0",
            "-f", "image2",
            "-start_number", "0",
            outputPattern
        )
        execute(arguments, sourceFrames.size, onProgress)
        val optimizedFiles = (0 until sourceFrames.size).map { index ->
            File(outputDir, "frame_%05d.jpg".format(index)).also { file ->
                check(file.isFile && file.length() > 0L) {
                    "A otimização não gerou o frame ${index + 1}."
                }
                validateJpeg(file)
            }
        }
        return optimizedFiles.mapIndexed { index, file ->
            val crc = CRC32()
            BufferedInputStream(FileInputStream(file), 256 * 1024).use { input ->
                val buffer = ByteArray(256 * 1024)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    crc.update(buffer, 0, count)
                }
            }
            onProgress(index + 1, optimizedFiles.size)
            ExtractedFrame(file, file.length(), crc.value)
        }
    }

    private fun buildArguments(
        input: File,
        outputPattern: String,
        info: MediaInfo,
        selectedIndices: List<Int>,
        allFramesSelected: Boolean
    ): List<String> {
        val arguments = mutableListOf(
            "-hide_banner", "-loglevel", "error", "-y",
            "-threads", "0",
            "-i", input.absolutePath,
            "-map", "0:v:0", "-an", "-sn", "-dn"
        )
        val filters = mutableListOf("scale=" + info.width + ":" + info.height + ":flags=lanczos", "setsar=1", when { info.isGif -> "format=rgba"; info.isMp4 -> "format=yuvj444p"; else -> "format=rgb24" })
        if (!allFramesSelected) {
            filters += "select=" + selectedIndices.joinToString("+") { "eq(n\\,$it)" }
        }
        arguments += listOf("-vf", filters.joinToString(","))
        arguments += listOf(
            "-fps_mode", "passthrough",
            "-threads", "0",
            "-c:v", if (info.isMp4) "mjpeg" else "png",
            if (info.isMp4) "-q:v" else "-compression_level", if (info.isMp4) "2" else "9",
            "-start_number", "0",
            "-f", "image2",
            outputPattern
        )
        return arguments
    }

    private fun validateJpeg(file: File) {
        FileInputStream(file).use { input ->
            check(input.read() == 0xFF && input.read() == 0xD8) {
                "O FFmpeg gerou um JPEG inválido: ${file.name}"
            }
        }
    }

    private fun validatePngDimensions(file: File, expectedWidth: Int, expectedHeight: Int) {
        val header = ByteArray(24)
        FileInputStream(file).use { input ->
            var offset = 0
            while (offset < header.size) {
                val count = input.read(header, offset, header.size - offset)
                check(count > 0) { "PNG inválido ou truncado: ${file.name}" }
                offset += count
            }
        }
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        check(header.copyOfRange(0, 8).contentEquals(signature)) {
            "O FFmpeg gerou um PNG inválido: ${file.name}"
        }
        fun readInt(start: Int): Int =
            ((header[start].toInt() and 0xFF) shl 24) or
                ((header[start + 1].toInt() and 0xFF) shl 16) or
                ((header[start + 2].toInt() and 0xFF) shl 8) or
                (header[start + 3].toInt() and 0xFF)
        val width = readInt(16)
        val height = readInt(20)
        require(width == expectedWidth && height == expectedHeight) {
            "A resolução extraída pelo FFmpeg (${width}×${height}) difere da analisada (${expectedWidth}×${expectedHeight})."
        }
    }

    private fun copyInput(context: Context, uri: Uri, destination: File) {
        val source = context.contentResolver.openInputStream(uri)
            ?: error("Não foi possível abrir a mídia selecionada.")
        source.use { input ->
            BufferedInputStream(input, 256 * 1024).use { bufferedInput ->
                BufferedOutputStream(FileOutputStream(destination), 256 * 1024).use { output ->
                    bufferedInput.copyTo(output, 256 * 1024)
                }
            }
        }
        check(destination.length() > 0L) { "O arquivo de mídia está vazio." }
    }

    private suspend fun execute(
        arguments: List<String>,
        expectedFrames: Int,
        onProgress: (Int, Int) -> Unit
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        val activeSession = AtomicReference<FFmpegSession?>(null)
        val session = FFmpegKit.executeWithArgumentsAsync(
            arguments.toTypedArray(),
            { finished ->
                if (continuation.isActive) {
                    if (ReturnCode.isSuccess(finished.returnCode)) {
                        continuation.resume(Unit)
                    } else {
                        val details = finished.failStackTrace ?: finished.output.orEmpty()
                        continuation.resumeWithException(
                            IllegalStateException(
                                "Falha na extração FFmpeg (código ${finished.returnCode}). " +
                                    details.takeLast(1800)
                            )
                        )
                    }
                }
            },
            null,
            { statistics ->
                if (continuation.isActive) {
                    val frames = statistics.videoFrameNumber.toInt().coerceIn(0, expectedFrames)
                    if (frames > 0) onProgress(frames, expectedFrames)
                }
            }
        )
        activeSession.set(session)
        continuation.invokeOnCancellation {
            activeSession.get()?.let { FFmpegKit.cancel(it.sessionId) }
        }
    }
}
