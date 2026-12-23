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
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object MrcGenerator {
 fun generate(context: Context, uri: Uri, cacheDir: File, outputDir: File, info: MediaInfo, onProgress: (Float) -> Unit = {}): File {
  require(info.frameCount > 0 && info.folderCount > 0) { "A mídia não contém quadros válidos." }
  val work = File(cacheDir, "mrc-work").apply { deleteRecursively(); mkdirs() }
  val framesDir = File(work, "frames").apply { mkdirs() }
  val gifBytes = if (info.isGif) context.contentResolver.openInputStream(uri)?.use { it.readBytes() } else null
  val movie = gifBytes?.let { Movie.decodeStream(ByteArrayInputStream(it)) }
  require(!info.isGif || movie != null) { "Não foi possível decodificar o GIF." }
  val retriever = if (!info.isGif) MediaMetadataRetriever().apply { setDataSource(context, uri) } else null
  try {
   info.frameTimestampsMs.forEachIndexed { index, timestamp ->
    val bitmap = if (movie != null) {
     val frame = Bitmap.createBitmap(info.width, info.height, Bitmap.Config.ARGB_8888)
     movie.setTime(timestamp.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
     movie.draw(Canvas(frame), 0f, 0f)
     frame
    } else {
     retriever!!.getFrameAtTime(timestamp * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
      ?: error("Falha ao decodificar o quadro $index.")
    }
    val normalized = normalize(bitmap, info.width, info.height)
    val frameFile = File(framesDir, "frame_%05d.png".format(index))
    FileOutputStream(frameFile).use { check(normalized.compress(Bitmap.CompressFormat.PNG, 100, it)) { "Falha ao codificar PNG $index." } }
    if (normalized !== bitmap) normalized.recycle()
    bitmap.recycle()
    onProgress((index + 1).toFloat() / info.frameCount * 0.9f)
   }
  } finally { retriever?.release() }
  val fps = info.outputFps
  val desc = buildString { append("${info.width} ${info.height} $fps\n"); repeat(info.folderCount) { append("c 1 0 part$it\n") } }
  outputDir.mkdirs()
  val output = File(outputDir, "CustomBoot-${System.currentTimeMillis()}.mrc")
  try {
   ZipOutputStream(BufferedOutputStream(FileOutputStream(output))).use { zip ->
    zip.setLevel(9)
    zip.putNextEntry(ZipEntry("desc.txt")); zip.write(desc.toByteArray(Charsets.UTF_8)); zip.closeEntry()
    for (part in 0 until info.folderCount) {
     zip.putNextEntry(ZipEntry("part$part/")); zip.closeEntry()
     for (index in part * 52 until minOf(part * 52 + 52, info.frameCount)) {
      val frame = File(framesDir, "frame_%05d.png".format(index))
      zip.putNextEntry(ZipEntry("part$part/1_${index.toString().padStart(5, '0')}.png"))
      frame.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
     }
    }
   }
   validate(output, info.frameCount, info.folderCount)
   onProgress(1f)
  } catch (error: Exception) { output.delete(); throw error }
  finally { work.deleteRecursively() }
  return output
 }
 private fun normalize(source: Bitmap, width: Int, height: Int): Bitmap {
  if (source.width == width && source.height == height) return source
  val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val scale = minOf(width.toFloat() / source.width, height.toFloat() / source.height)
  val w = source.width * scale; val h = source.height * scale
  val left = (width - w) / 2f; val top = (height - h) / 2f
  val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
  val canvas = Canvas(output); canvas.drawColor(android.graphics.Color.BLACK)
  canvas.drawBitmap(source, null, android.graphics.RectF(left, top, left + w, top + h), paint)
  return output
 }
 private fun validate(file: File, expectedFrames: Int, expectedParts: Int) {
  ZipFile(file).use { zip ->
   require(zip.getEntry("desc.txt") != null) { "desc.txt ausente no arquivo final." }
   var total = 0
   repeat(expectedParts) { part ->
    val entries = zip.entries().asSequence().filter { it.name.startsWith("part$part/") && it.name.endsWith(".png") }.count()
    require(entries in 1..52) { "Quantidade inválida de imagens em part$part." }
    total += entries
   }
   require(total == expectedFrames) { "Validação falhou: $total/$expectedFrames quadros." }
   val desc = zip.getInputStream(zip.getEntry("desc.txt")).bufferedReader().use { it.readLines() }
   require(desc.size == expectedParts + 1 && desc.drop(1).mapIndexed { i, line -> line == "c 1 0 part$i" }.all { it }) { "desc.txt não corresponde às pastas geradas." }
   zip.entries().asSequence().filterNot { it.isDirectory }.forEach { entry ->
    zip.getInputStream(entry).use { input -> val buffer = ByteArray(8192); while (input.read(buffer) != -1) Unit }
   }
  }
 }
}
