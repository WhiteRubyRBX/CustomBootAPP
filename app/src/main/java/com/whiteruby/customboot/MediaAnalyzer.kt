package com.whiteruby.customboot
import android.content.Context
import android.graphics.Movie
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

data class MediaInfo(
 val durationMs: Long,
 val width: Int,
 val height: Int,
 val sourceFps: Double,
 val isGif: Boolean,
 val frameTimestampsMs: List<Long>
) {
 val outputFps: Int get() = sourceFps.coerceAtMost(30.0).roundToInt().coerceIn(1, 30)
 val frameCount: Int get() = frameTimestampsMs.size
 val folderCount: Int get() = (frameCount + 51) / 52
}
object MediaAnalyzer {
 fun analyze(context: Context, uri: Uri): MediaInfo {
  val mime = context.contentResolver.getType(uri).orEmpty()
  val gif = mime.equals("image/gif", true) || uri.toString().substringBefore('?').endsWith(".gif", true)
  return if (gif) analyzeGif(context, uri) else analyzeVideo(context, uri)
 }
 private fun analyzeVideo(context: Context, uri: Uri): MediaInfo {
  val retriever = MediaMetadataRetriever().apply { setDataSource(context, uri) }
  val duration: Long
  val width: Int
  val height: Int
  val rotation: Int
  try {
   duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: error("Duração do vídeo indisponível.")
   width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
   height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
   rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
  } finally { retriever.release() }
  require(duration in 1..15_000) { "A primeira versão aceita mídias com duração máxima de 15 segundos." }
  require(width > 0 && height > 0) { "Vídeo sem dimensões válidas." }
  val sourceTimes = readVideoTimestamps(context, uri)
  val fps = sourceTimes.size * 1000.0 / duration
  val selected = if (fps <= 30.0) sourceTimes else sampleAtThirtyFps(sourceTimes, duration)
  return MediaInfo(duration, if (rotation % 180 == 0) width else height, if (rotation % 180 == 0) height else width, fps, false, selected)
 }
 private fun readVideoTimestamps(context: Context, uri: Uri): List<Long> {
  val extractor = MediaExtractor()
  extractor.setDataSource(context, uri, null)
  try {
   var track = -1
   for (i in 0 until extractor.trackCount) {
    if (extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) { track = i; break }
   }
   require(track >= 0) { "Nenhuma faixa de vídeo encontrada." }
   extractor.selectTrack(track)
   val timestamps = mutableListOf<Long>()
   while (extractor.sampleTime >= 0) {
    timestamps.add(extractor.sampleTime / 1000L)
    extractor.advance()
   }
   require(timestamps.isNotEmpty()) { "Não foi possível localizar quadros no vídeo." }
   return timestamps.distinct().sorted()
  } finally { extractor.release() }
 }
 private fun analyzeGif(context: Context, uri: Uri): MediaInfo {
  val bytes = context.contentResolver.openInputStream(uri)?.use { input -> ByteArrayOutputStream().also { input.copyTo(it) }.toByteArray() } ?: error("Não foi possível abrir o GIF.")
  val movie = Movie.decodeStream(ByteArrayInputStream(bytes)) ?: error("GIF inválido ou não suportado.")
  val delays = GifTiming.frameDelays(bytes)
  require(movie.width() > 0 && movie.height() > 0) { "Dimensões inválidas no GIF." }
  require(delays.isNotEmpty()) { "Não foi possível identificar os quadros e tempos do GIF." }
  val timestamps = mutableListOf<Long>()
  var cursor = 0L
  delays.forEach { delay -> timestamps.add(cursor); cursor += delay }
  val duration = cursor.coerceAtLeast(1)
  require(duration <= 15_000) { "A primeira versão aceita mídias com duração máxima de 15 segundos." }
  val fps = delays.size * 1000.0 / duration
  val selected = if (fps <= 30.0) timestamps else sampleAtThirtyFps(timestamps, duration)
  return MediaInfo(duration, movie.width(), movie.height(), fps, true, selected)
 }
 private fun sampleAtThirtyFps(source: List<Long>, durationMs: Long): List<Long> {
  val result = mutableListOf<Long>()
  var cursor = 0
  var target = 0.0
  while (target < durationMs && cursor < source.size) {
   while (cursor + 1 < source.size && abs(source[cursor + 1] - target) <= abs(source[cursor] - target)) cursor++
   result.add(source[cursor])
   cursor++
   target += 1000.0 / 30.0
  }
  return result.distinct()
 }
}
object GifTiming {
 fun frameDelays(data: ByteArray): List<Int> {
  val delays = mutableListOf<Int>()
  if (data.size < 13 || data[0] != 'G'.code.toByte()) return delays
  var i = 13
  val packed = data[10].toInt() and 0xFF
  if (packed and 0x80 != 0) i += 3 * (1 shl ((packed and 7) + 1))
  while (i < data.size) {
   when (data[i++].toInt() and 0xFF) {
    0x21 -> {
     if (i >= data.size) break
     val label = data[i++].toInt() and 0xFF
     if (label == 0xF9 && i + 5 < data.size) {
      val size = data[i++].toInt() and 0xFF
      if (size == 4 && i + 4 < data.size) {
       i++
       val delay = ((data[i].toInt() and 0xFF) or ((data[i + 1].toInt() and 0xFF) shl 8)) * 10
       delays.add(delay.coerceAtLeast(10)); i += 3
      }
     }
     while (i < data.size) { val n = data[i++].toInt() and 0xFF; if (n == 0) break; i += n }
    }
    0x2C -> {
     if (i + 9 >= data.size) break
     val local = data[i + 8].toInt() and 0xFF
     i += 9
     if (local and 0x80 != 0) i += 3 * (1 shl ((local and 7) + 1))
     if (i >= data.size) break
     i++
     while (i < data.size) { val n = data[i++].toInt() and 0xFF; if (n == 0) break; i += n }
    }
    0x3B -> break
    else -> break
   }
  }
  return delays
 }
}
