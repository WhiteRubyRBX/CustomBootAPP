package com.whiteruby.customboot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.whiteruby.customboot.R

/*
 * Define as cores e a tipografia compartilhadas por todas as telas.
 * O tema escuro é a aparência principal do aplicativo.
 */
@Composable
internal fun CustomBootTheme(
    dark: Boolean,
    content: @Composable () -> Unit
) {
    val colors = if (dark) {
        darkColorScheme(
            primary = Brand,
            onPrimary = Color(0xFF271006),
            primaryContainer = Color(0xFF512817),
            onPrimaryContainer = Color(0xFFFFDCCB),
            secondary = Lavender,
            onSecondary = Color(0xFF251C3C),
            secondaryContainer = Color(0xFF342B49),
            onSecondaryContainer = Color(0xFFE8DEFF),
            tertiary = Mint,
            onTertiary = Color(0xFF10251D),
            background = CanvasDark,
            onBackground = Color(0xFFF4F1F0),
            surface = SurfaceDark,
            onSurface = Color(0xFFF4F1F0),
            surfaceVariant = SurfaceDarkRaised,
            onSurfaceVariant = TextMutedDark,
            surfaceContainer = SurfaceDark,
            surfaceContainerHigh = SurfaceDarkRaised,
            outline = OutlineDark,
            outlineVariant = Color(0xFF2B2E38),
            error = Color(0xFFFF8B9B)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFB64B25),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE1D4),
            onPrimaryContainer = Color(0xFF4A1907),
            secondary = Color(0xFF66519A),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFECE5FF),
            onSecondaryContainer = Color(0xFF2E2252),
            tertiary = Color(0xFF236B4D),
            onTertiary = Color.White,
            background = CanvasLight,
            onBackground = Color(0xFF211A18),
            surface = SurfaceLight,
            onSurface = Color(0xFF211A18),
            surfaceVariant = Color(0xFFF0EAE7),
            onSurfaceVariant = Color(0xFF625854),
            surfaceContainer = SurfaceLight,
            surfaceContainerHigh = SurfaceLightRaised,
            outline = Color(0xFFBEB2AD),
            outlineVariant = Color(0xFFE5DCD8),
            error = Color(0xFFB32645)
        )
    }

    val base = Typography()
    val display = FontFamily(Font(R.font.fredoka, FontWeight.Normal))
    val typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        displayMedium = base.displayMedium.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = display, fontWeight = FontWeight.SemiBold)
    )

    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
