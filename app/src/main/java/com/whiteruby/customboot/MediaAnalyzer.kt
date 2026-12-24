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
import android.content.Context
import android.graphics.Movie
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.graphics.Point
import android.view.WindowManager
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
 val frameTimestampsMs: List<Long>,
 val frameIndices: List<Int> = frameTimestampsMs.indices.toList(),
 val sourceFrameCount: Int = frameTimestampsMs.size
) {
 val outputFps: Int get() = sourceFps.coerceAtMost(30.0).roundToInt().coerceIn(1, 30)
 val frameCount: Int get() = frameTimestampsMs.size
 val loopCount: Int get() = if (durationMs <= 7_500L) ((14_000L + durationMs - 1) / durationMs).toInt() else 1
 val outputFrameCount: Int get() = Math.multiplyExact(frameCount, loopCount)
 val folderCount: Int get() = (outputFrameCount + 51) / 52
}
object MediaAnalyzer {
 private fun screenSize(context: Context): Pair<Int, Int> {
  val point = Point()
  val manager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  @Suppress("DEPRECATION")
  manager.defaultDisplay.getRealSize(point)
  val width = point.x.coerceAtLeast(1)
  val height = point.y.coerceAtLeast(1)
  return minOf(width, height) to maxOf(width, height)
 }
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
  val selectedIndices = if (fps <= 30.0) sourceTimes.indices.toList()
      else sampleIndicesAtThirtyFps(sourceTimes, duration)
  val selected = selectedIndices.map(sourceTimes::get)
  val (screenWidth, screenHeight) = screenSize(context)
  return MediaInfo(duration, screenWidth, screenHeight, fps, false, selected, selectedIndices, sourceTimes.size)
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
  val selectedIndices = if (fps <= 30.0) delays.indices.toList()
      else sampleIndicesAtThirtyFps(timestamps, duration)
  val selected = selectedIndices.map(timestamps::get)
  val (screenWidth, screenHeight) = screenSize(context)
  return MediaInfo(duration, screenWidth, screenHeight, fps, true, selected, selectedIndices, delays.size)
 }
 private fun sampleIndicesAtThirtyFps(source: List<Long>, durationMs: Long): List<Int> {
  val result = mutableListOf<Int>()
  var cursor = 0
  var target = 0.0
  while (target < durationMs && cursor < source.size) {
   while (cursor + 1 < source.size &&
       abs(source[cursor + 1] - target) <= abs(source[cursor] - target)) cursor++
   result.add(cursor)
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
  var offset = 13
  val packed = data[10].toInt() and 0xFF
  if (packed and 0x80 != 0) offset += 3 * (1 shl ((packed and 7) + 1))
  while (offset < data.size) {
   when (data[offset++].toInt() and 0xFF) {
    0x21 -> {
     if (offset >= data.size) break
     val label = data[offset++].toInt() and 0xFF
     if (label == 0xF9) {
      if (offset >= data.size) break
      val blockSize = data[offset++].toInt() and 0xFF
      if (blockSize != 4 || offset + blockSize > data.size) break
      offset++
      val delay = ((data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)) * 10
      delays.add(delay.coerceAtLeast(10))
      offset = skipSubBlocks(data, offset + 3)
     } else offset = skipSubBlocks(data, offset)
    }
    0x2C -> {
     if (offset + 9 > data.size) break
     val localPacked = data[offset + 8].toInt() and 0xFF
     offset += 9
     if (localPacked and 0x80 != 0) offset += 3 * (1 shl ((localPacked and 7) + 1))
     if (offset >= data.size) break
     offset++
     offset = skipSubBlocks(data, offset)
    }
    0x3B -> break
    else -> break
   }
  }
  return delays
 }
 private fun skipSubBlocks(data: ByteArray, start: Int): Int {
  var offset = start
  while (offset < data.size) {
   val size = data[offset++].toInt() and 0xFF
   if (size == 0) return offset
   if (offset + size > data.size) return data.size
   offset += size
  }
  return offset
 }
}
