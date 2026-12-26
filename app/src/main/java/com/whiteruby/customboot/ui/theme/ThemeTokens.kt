package com.whiteruby.customboot.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/* Define as cores básicas da identidade visual e usa o tema escuro como padrão. */
internal val Brand = Color(0xFFFF8758)
internal val BrandPressed = Color(0xFFE96E40)
internal val Lavender = Color(0xFFC4AEFF)
internal val LavenderSoft = Color(0xFFD8C9FF)
internal val Mint = Color(0xFF8DDFC0)
internal val Orange = Brand

internal val CanvasLight = Color(0xFFF5F2EF)
internal val SurfaceLight = Color(0xFFFFFDFC)
internal val SurfaceLightRaised = Color(0xFFFFFFFF)
internal val CanvasDark = Color(0xFF111217)
internal val SurfaceDark = Color(0xFF1A1C24)
internal val SurfaceDarkRaised = Color(0xFF222530)
internal val OutlineDark = Color(0xFF363A46)
internal val TextMutedDark = Color(0xFFB5B8C4)

internal val LocalReduceMotion = staticCompositionLocalOf { false }

internal object MotionTokens {
    const val Fast = 140
    const val Standard = 220
    const val Emphasized = 320
    const val PageEnter = 280
    const val PageExit = 170
}
