package com.whiteruby.customboot

import android.content.Context

internal data class ConversionSettings(
    val maxDurationSeconds: Int = 15,
    val maxFps: Int = 30,
    val framesPerFolder: Int = 52,
    val shortMediaThresholdMs: Long = 7_500L,
    val shortMediaLoopTargetMs: Long = 14_000L
) {
    val maxDurationMs: Long get() = maxDurationSeconds * 1_000L
}

internal object ConversionSettingsStore {
    private const val PREFS = "conversion_settings"
    fun load(context: Context): ConversionSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return ConversionSettings(
            maxDurationSeconds = p.getInt("max_duration_seconds", 15).coerceIn(1, 60),
            maxFps = p.getInt("max_fps", 30).coerceIn(1, 60),
            framesPerFolder = p.getInt("frames_per_folder", 52).coerceIn(1, 52),
            shortMediaThresholdMs = p.getInt("short_threshold_seconds", 7).coerceIn(1, 15) * 1_000L,
            shortMediaLoopTargetMs = p.getInt("short_loop_target_seconds", 14).coerceIn(1, 30) * 1_000L
        )
    }
    fun save(context: Context, settings: ConversionSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("max_duration_seconds", settings.maxDurationSeconds.coerceIn(1, 60))
            .putInt("max_fps", settings.maxFps.coerceIn(1, 60))
            .putInt("frames_per_folder", settings.framesPerFolder.coerceIn(1, 52))
            .putInt("short_threshold_seconds", (settings.shortMediaThresholdMs / 1_000L).toInt().coerceIn(1, 15))
            .putInt("short_loop_target_seconds", (settings.shortMediaLoopTargetMs / 1_000L).toInt().coerceIn(1, 30))
            .apply()
    }
}
