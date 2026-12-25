package com.whiteruby.customboot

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
 val sourceFrameCount: Int = frameTimestampsMs.size,
 val conversionSettings: ConversionSettings = ConversionSettings(),
 val isMp4: Boolean = false
) {
 val frameExtension: String get() = if (isMp4) "jpg" else "png"
 val outputFps: Int get() = sourceFps.coerceAtMost(conversionSettings.maxFps.toDouble()).roundToInt().coerceIn(1, conversionSettings.maxFps)
 val frameCount: Int get() = frameTimestampsMs.size
 val loopCount: Int get() = if (durationMs <= conversionSettings.shortMediaThresholdMs) ((conversionSettings.shortMediaLoopTargetMs + durationMs - 1) / durationMs).toInt() else 1
 val outputFrameCount: Int get() = Math.multiplyExact(frameCount, loopCount)
 val folderCount: Int get() = (outputFrameCount + conversionSettings.framesPerFolder - 1) / conversionSettings.framesPerFolder
}
object MediaAnalyzer {
  private const val MAX_GIF_BYTES = 32 * 1024 * 1024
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
  val settings = ConversionSettingsStore.load(context)
  val mime = context.contentResolver.getType(uri).orEmpty()
  val gif = mime.equals("image/gif", true) || uri.toString().substringBefore('?').endsWith(".gif", true)
  return if (gif) analyzeGif(context, uri, settings) else analyzeVideo(context, uri, settings)
 }
 private fun analyzeVideo(context: Context, uri: Uri, settings: ConversionSettings): MediaInfo {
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
  if (duration !in 1..settings.maxDurationMs) {
   if (uri.scheme == "android.resource" && duration > 15_000L) {
    val requiredSeconds = ((duration + 999L) / 1_000L).toInt()
    val developerMode = context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
     .getBoolean("developer_mode", false)
    val message = if (!developerMode) {
     "Este vídeo predefinido dura ${"%.1f".format(duration / 1_000.0)} s. Para gerar o .mrc, ative o Modo desenvolvedor em Configurações e aumente a duração máxima para pelo menos $requiredSeconds s. Vídeos longos podem apresentar erros na conversão ou na aplicação."
    } else {
     "Este vídeo predefinido dura ${"%.1f".format(duration / 1_000.0)} s. Aumente a duração máxima nas configurações do Modo desenvolvedor para pelo menos $requiredSeconds s. Vídeos longos podem apresentar erros na conversão ou na aplicação."
    }
    throw IllegalArgumentException(message)
   }
   throw IllegalArgumentException("A duração máxima configurada é de ${settings.maxDurationSeconds} segundos.")
  }
  require(width > 0 && height > 0) { "Vídeo sem dimensões válidas." }
  val sourceTimes = readVideoTimestamps(context, uri)
  val fps = sourceTimes.size * 1000.0 / duration
  val selectedIndices = if (fps <= settings.maxFps.toDouble()) sourceTimes.indices.toList()
      else sampleIndicesAtFps(sourceTimes, duration, settings.maxFps)
  val selected = selectedIndices.map(sourceTimes::get)
  val (screenWidth, screenHeight) = screenSize(context)
  // Os vídeos de exemplo são recursos internos (android.resource://) e nem
  // sempre recebem MIME/extensão do ContentResolver. Todos esses recursos
  // desta biblioteca são MP4, portanto devem seguir a extração JPEG.
  val isMp4 = uri.scheme == "android.resource" ||
      mimeType(context, uri).equals("video/mp4", true) ||
      uri.toString().substringBefore('?').substringAfterLast('/').substringAfterLast('.', "").equals("mp4", true)
  return MediaInfo(duration, screenWidth, screenHeight, fps, false, selected, selectedIndices, sourceTimes.size, settings, isMp4)
 }
 private fun mimeType(context: Context, uri: Uri): String = context.contentResolver.getType(uri).orEmpty()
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
 private fun analyzeGif(context: Context, uri: Uri, settings: ConversionSettings): MediaInfo {
  val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
   val output = ByteArrayOutputStream()
   val buffer = ByteArray(8 * 1024)
   var totalBytes = 0
   while (true) {
    val count = input.read(buffer)
    if (count < 0) break
    totalBytes += count
    require(totalBytes <= MAX_GIF_BYTES) {
     "O GIF excede o limite de 32 MB. Reduza o tamanho do arquivo antes de importar."
    }
    output.write(buffer, 0, count)
   }
   output.toByteArray()
  } ?: error("Não foi possível abrir o GIF.")
  val movie = Movie.decodeStream(ByteArrayInputStream(bytes)) ?: error("GIF inválido ou não suportado.")
  val delays = GifTiming.frameDelays(bytes)
  require(movie.width() > 0 && movie.height() > 0) { "Dimensões inválidas no GIF." }
  require(delays.isNotEmpty()) { "Não foi possível identificar os quadros e tempos do GIF." }
  val timestamps = mutableListOf<Long>()
  var cursor = 0L
  delays.forEach { delay -> timestamps.add(cursor); cursor += delay }
  val duration = cursor.coerceAtLeast(1)
  require(duration <= settings.maxDurationMs) { "A duração máxima configurada é de ${settings.maxDurationSeconds} segundos." }
  val fps = delays.size * 1000.0 / duration
  val selectedIndices = if (fps <= settings.maxFps.toDouble()) delays.indices.toList()
      else sampleIndicesAtFps(timestamps, duration, settings.maxFps)
  val selected = selectedIndices.map(timestamps::get)
  val (screenWidth, screenHeight) = screenSize(context)
  return MediaInfo(duration, screenWidth, screenHeight, fps, true, selected, selectedIndices, delays.size, settings)
 }
 private fun sampleIndicesAtFps(source: List<Long>, durationMs: Long, fpsLimit: Int): List<Int> {
  val result = mutableListOf<Int>()
  var cursor = 0
  var target = 0.0
  while (target < durationMs && cursor < source.size) {
   while (cursor + 1 < source.size &&
       abs(source[cursor + 1] - target) <= abs(source[cursor] - target)) cursor++
   result.add(cursor)
   cursor++
   target += 1000.0 / fpsLimit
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
