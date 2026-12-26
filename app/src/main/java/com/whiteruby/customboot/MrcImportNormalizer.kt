package com.whiteruby.customboot

import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

internal data class MrcImportResult(
    val frameCount: Int,
    val folderCount: Int,
    val width: Int,
    val height: Int,
    val fps: Int
)

/*
 * Lê arquivos ZIP de boot animation e identifica sua estrutura.
 * Depois, organiza o conteúdo no formato MRC usado pelo aplicativo.
 */
internal object MrcImportNormalizer {
    private const val MAX_ARCHIVE_BYTES = 512L * 1024L * 1024L
    private const val MAX_FRAME_BYTES = 32 * 1024 * 1024
    private const val FRAMES_PER_FOLDER = 52
    private const val MAX_FRAMES = 99_999

    private data class SourceFrame(
        val entry: ZipEntry,
        val sourcePart: String,
        val sequence: Long,
        val extension: String
    )

    fun normalize(source: File, destination: File): MrcImportResult {
        require(source.isFile && source.length() in 1..MAX_ARCHIVE_BYTES) {
            "O arquivo está vazio ou excede o limite de 512 MB."
        }
        val temporary = File(destination.parentFile, destination.name + ".normalizing")
        temporary.delete()
        try {
            val result = ZipFile(source).use { zip -> inspectAndRewrite(zip, temporary) }
            check(temporary.isFile && temporary.length() > 0L) {
                "A reorganização do arquivo MRC não foi concluída."
            }
            check(temporary.renameTo(destination)) {
                "Não foi possível salvar o arquivo reorganizado na biblioteca."
            }
            return result
        } finally {
            temporary.delete()
        }
    }

    private fun inspectAndRewrite(zip: ZipFile, output: File): MrcImportResult {
        val entries = zip.entries().asSequence().toList()
        val files = entries.filterNot { it.isDirectory }
        require(entries.isNotEmpty() && entries.size <= MAX_FRAMES + 10_000) {
            "O ZIP está vazio ou contém entradas demais."
        }
        val names = entries.map { it.name }
        require(names.distinct().size == names.size) { "O arquivo contém caminhos ZIP duplicados." }
        require(names.all(::isSafeZipPath)) { "O arquivo contém caminhos inválidos ou inseguros." }

        val descCandidates = files.filter { it.name.substringAfterLast('/') == "desc.txt" }
        require(descCandidates.size == 1) {
            "Não foi possível identificar um único desc.txt na estrutura do arquivo."
        }
        val descEntry = descCandidates.single()
        val prefix = descEntry.name.removeSuffix("desc.txt")
        require(prefix.isEmpty() || prefix.matches(Regex("[A-Za-z0-9._-]+/"))) {
            "O desc.txt está dentro de uma estrutura de pastas não reconhecida."
        }
        val relativeFiles = files.associateBy { it.name.removePrefix(prefix) }
        require(relativeFiles.size == files.size && relativeFiles.containsKey("desc.txt")) {
            "O arquivo mistura conteúdo de pastas diferentes."
        }

        val descText = String(readEntry(zip, descEntry, 4096), Charsets.UTF_8).removePrefix("\uFEFF")
        val descLines = descText.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        val header = descLines.firstOrNull()?.split(Regex("\\s+"))
            ?.mapNotNull(String::toIntOrNull).orEmpty()
        require(header.size == 3 && header[0] in 1..8192 && header[1] in 1..8192 && header[2] in 1..60) {
            "O cabeçalho do desc.txt precisa informar largura, altura e FPS válidos."
        }
        val declaredParts = descLines.drop(1).mapNotNull { line ->
            Regex("^[pc]\\s+\\d+\\s+\\d+\\s+(part[0-9]+)$")
                .matchEntire(line)?.groupValues?.get(1)
        }
        require(declaredParts.isNotEmpty() && declaredParts.size == descLines.size - 1) {
            "O desc.txt contém instruções de reprodução ou pastas partN inválidas."
        }
        require(declaredParts.distinct().size == declaredParts.size) {
            "O desc.txt declara uma mesma pasta mais de uma vez."
        }

        val frameName = Regex("^(.*?)([0-9]+)\\.(png|jpe?g)$", RegexOption.IGNORE_CASE)
        val sourceFrames = mutableListOf<SourceFrame>()
        for ((relativeName, entry) in relativeFiles) {
            if (relativeName == "desc.txt") continue
            val slash = relativeName.indexOf('/')
            require(slash > 0) { "Entrada não reconhecida na raiz do ZIP: $relativeName" }
            val part = relativeName.substring(0, slash)
            require(part in declaredParts) { "A pasta $part não foi declarada no desc.txt." }
            val fileName = relativeName.substring(slash + 1)
            val match = frameName.matchEntire(fileName)
                ?: error("Quadro com nome ou formato não reconhecido: $relativeName")
            val sequence = match.groupValues[2].toLongOrNull()
                ?: error("Numeração inválida no quadro $relativeName.")
            val extension = match.groupValues[3].lowercase().let { if (it == "jpeg") "jpg" else it }
            sourceFrames += SourceFrame(entry, part, sequence, extension)
        }

        require(sourceFrames.isNotEmpty() && sourceFrames.size <= MAX_FRAMES) {
            "O arquivo não contém quadros válidos ou excede o limite de $MAX_FRAMES quadros."
        }
        val extensions = sourceFrames.map { it.extension }.distinct()
        require(extensions.size == 1) {
            "O arquivo mistura PNG e JPEG. Exporte os quadros em um único formato antes de importar."
        }

        val orderedFrames = mutableListOf<SourceFrame>()
        for (part in declaredParts) {
            val frames = sourceFrames.filter { it.sourcePart == part }.sortedBy { it.sequence }
            require(frames.isNotEmpty()) { "A pasta $part não contém quadros." }
            val start = frames.first().sequence
            require(frames.indices.all { index -> frames[index].sequence == start + index }) {
                "A sequência de quadros da pasta $part contém números ausentes ou repetidos."
            }
            orderedFrames += frames
        }
        require(orderedFrames.size == sourceFrames.size) {
            "Nem todos os quadros puderam ser associados às pastas declaradas."
        }

        val extension = extensions.single()
        val fps = header[2].coerceIn(1, 30)
        var width = -1
        var height = -1
        var totalBytes = 0L
        val folderCount = (orderedFrames.size + FRAMES_PER_FOLDER - 1) / FRAMES_PER_FOLDER

        ZipOutputStream(output.outputStream().buffered(256 * 1024)).use { out ->
            writeStored(out, "desc.txt", buildString {
                append(header[0]).append(' ').append(header[1]).append(' ').append(fps).append('\n')
                repeat(folderCount) { append("c 1 0 part").append(it).append('\n') }
            }.toByteArray(Charsets.UTF_8))

            repeat(folderCount) { part ->
                writeStored(out, "part$part/", ByteArray(0))
                val first = part * FRAMES_PER_FOLDER
                val last = minOf(first + FRAMES_PER_FOLDER, orderedFrames.size)
                for (index in first until last) {
                    val frame = orderedFrames[index]
                    val bytes = readEntry(zip, frame.entry, MAX_FRAME_BYTES)
                    totalBytes += bytes.size
                    require(totalBytes <= MAX_ARCHIVE_BYTES) {
                        "O conteúdo descompactado excede o limite de 512 MB."
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    require(bounds.outWidth in 1..8192 && bounds.outHeight in 1..8192) {
                        "O quadro ${frame.entry.name} não é uma imagem válida ou excede 8192 × 8192."
                    }
                    val expectedMime = if (extension == "png") "image/png" else "image/jpeg"
                    require(bounds.outMimeType == expectedMime) {
                        "A extensão do quadro ${frame.entry.name} não corresponde ao formato real da imagem."
                    }
                    val verification = BitmapFactory.Options().apply { inSampleSize = 8 }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, verification)
                        ?: error("O quadro ${frame.entry.name} está corrompido ou incompleto.")
                    decoded.recycle()
                    if (width < 0) {
                        width = bounds.outWidth
                        height = bounds.outHeight
                    }
                    require(bounds.outWidth == width && bounds.outHeight == height) {
                        "Os quadros possuem resoluções diferentes. Todos precisam ter a mesma resolução."
                    }
                    val frameName = "part$part/1_${index.toString().padStart(5, '0')}.$extension"
                    writeStored(out, frameName, bytes)
                }
            }
        }

        if (width != header[0] || height != header[1]) {
            rewriteHeaderDimensions(output, width, height, fps, orderedFrames.size, extension)
        }
        validateNormalized(output, orderedFrames.size, folderCount, width, height, fps, extension)
        return MrcImportResult(orderedFrames.size, folderCount, width, height, fps)
    }

    private fun validateNormalized(
        file: File,
        frameCount: Int,
        folderCount: Int,
        width: Int,
        height: Int,
        fps: Int,
        extension: String
    ) {
        ZipFile(file).use { zip ->
            val entries = zip.entries().asSequence().toList()
            require(entries.size == 1 + folderCount + frameCount) {
                "A estrutura reorganizada contém entradas inesperadas."
            }
            val desc = checkNotNull(zip.getEntry("desc.txt")) { "desc.txt desapareceu durante a reorganização." }
            val lines = zip.getInputStream(desc).bufferedReader().use { it.readLines() }
            require(lines.firstOrNull() == "$width $height $fps" &&
                lines.drop(1) == List(folderCount) { "c 1 0 part$it" }) {
                "O desc.txt reorganizado não passou na validação."
            }
            for (part in 0 until folderCount) {
                val directory = checkNotNull(zip.getEntry("part$part/")) {
                    "A pasta part$part não foi criada corretamente."
                }
                require(directory.isDirectory) { "A entrada part$part não é uma pasta." }
                val first = part * FRAMES_PER_FOLDER
                val last = minOf(first + FRAMES_PER_FOLDER, frameCount)
                for (index in first until last) {
                    val name = "part$part/1_${index.toString().padStart(5, '0')}.$extension"
                    val frame = checkNotNull(zip.getEntry(name)) { "Quadro reorganizado ausente: $name" }
                    require(!frame.isDirectory && frame.method == ZipEntry.STORED) {
                        "O quadro $name não está no formato interno esperado."
                    }
                    readEntry(zip, frame, MAX_FRAME_BYTES)
                }
            }
        }
    }

    private fun rewriteHeaderDimensions(
        file: File,
        width: Int,
        height: Int,
        fps: Int,
        frameCount: Int,
        extension: String
    ) {
        val replacement = File(file.parentFile, file.name + ".header")
        try {
            ZipFile(file).use { source ->
                ZipOutputStream(replacement.outputStream().buffered(256 * 1024)).use { out ->
                    val folderCount = (frameCount + FRAMES_PER_FOLDER - 1) / FRAMES_PER_FOLDER
                    writeStored(out, "desc.txt", buildString {
                        append("$width $height $fps\\n")
                        repeat(folderCount) { append("c 1 0 part$it\\n") }
                    }.toByteArray(Charsets.UTF_8))
                    repeat(folderCount) { part ->
                        writeStored(out, "part$part/", ByteArray(0))
                        val first = part * FRAMES_PER_FOLDER
                        val last = minOf(first + FRAMES_PER_FOLDER, frameCount)
                        for (index in first until last) {
                            val name = "part$part/1_${index.toString().padStart(5, '0')}.$extension"
                            val entry = checkNotNull(source.getEntry(name)) { "Quadro normalizado ausente: $name" }
                            writeStored(out, name, readEntry(source, entry, MAX_FRAME_BYTES))
                        }
                    }
                }
            }
            check(replacement.renameTo(file)) { "Não foi possível atualizar as dimensões do desc.txt." }
        } finally {
            replacement.delete()
        }
    }

    private fun isSafeZipPath(name: String): Boolean {
        if (name.isBlank() || name.startsWith('/') || '\\' in name || ':' in name) return false
        val normalized = name.removeSuffix("/")
        if (normalized.isEmpty()) return false
        return normalized.split('/').none { it.isEmpty() || it == "." || it == ".." }
    }

    private fun readEntry(zip: ZipFile, entry: ZipEntry, limit: Int): ByteArray {
        require(!entry.isDirectory && entry.size in 1..limit.toLong()) {
            "Entrada inválida ou muito grande: ${entry.name}"
        }
        zip.getInputStream(entry).use { input ->
            val output = ByteArrayOutputStream(minOf(entry.size.toInt(), 1024 * 1024))
            val buffer = ByteArray(64 * 1024)
            val crc = CRC32()
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= limit) { "Entrada excede o limite permitido: ${entry.name}" }
                crc.update(buffer, 0, count)
                output.write(buffer, 0, count)
            }
            require(total == entry.size.toInt()) { "A entrada ZIP está incompleta: ${entry.name}" }
            require(crc.value == entry.crc) { "A verificação de integridade falhou no quadro/arquivo ${entry.name}." }
            return output.toByteArray()
        }
    }

    private fun writeStored(zip: ZipOutputStream, name: String, bytes: ByteArray) {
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
}
