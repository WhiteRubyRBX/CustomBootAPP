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

/**
 * Centralized visual system for the dark-first CustomBoot interface.
 * Motion preference is provided by the app root so every feature shares it.
 */
@Composable
internal fun CustomBootTheme(
    dark: Boolean,
    content: @Composable () -> Unit
) {
    val colors = if (dark) {
        darkColorScheme(
            primary = Brand,
            onPrimary = Color(0xFF220C00),
            primaryContainer = Color(0xFF4B2414),
            onPrimaryContainer = Color(0xFFFFD6C0),
            secondary = LavenderSoft,
            onSecondary = Color(0xFF220C00),
            secondaryContainer = Color(0xFF2C2223),
            onSecondaryContainer = Color(0xFFF5EDE8),
            tertiary = Mint,
            onTertiary = Color(0xFF102417),
            background = CanvasDark,
            onBackground = Color(0xFFF5EDE8),
            surface = SurfaceDark,
            onSurface = Color(0xFFF5EDE8),
            surfaceVariant = Color(0xFF2C2223),
            onSurfaceVariant = Color(0xFFBBABA8),
            outline = Color(0xFF4C3C3E),
            outlineVariant = Color(0xFF322728),
            error = Color(0xFFFF8DA1)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFFA93D08),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFFE0CF),
            onPrimaryContainer = Color(0xFF5C1F00),
            secondary = Color(0xFFA93D08),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFEFE9E7),
            onSecondaryContainer = Color(0xFF5C1F00),
            tertiary = Color(0xFF176B3A),
            onTertiary = Color.White,
            background = CanvasLight,
            onBackground = Color(0xFF211719),
            surface = Color.White,
            onSurface = Color(0xFF211719),
            surfaceVariant = Color(0xFFEFE9E7),
            onSurfaceVariant = Color(0xFF6C5C5E),
            outline = Color(0xFFCDBFBD),
            outlineVariant = Color(0xFFE5DCDA),
            error = Color(0xFFB3123A)
        )
    }

    val base = Typography()
    val fredoka = FontFamily(Font(R.font.fredoka, FontWeight.Normal))
    val typography = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = fredoka),
        displayMedium = base.displayMedium.copy(fontFamily = fredoka),
        displaySmall = base.displaySmall.copy(fontFamily = fredoka),
        headlineLarge = base.headlineLarge.copy(fontFamily = fredoka),
        headlineMedium = base.headlineMedium.copy(fontFamily = fredoka),
        headlineSmall = base.headlineSmall.copy(fontFamily = fredoka),
        titleLarge = base.titleLarge.copy(fontFamily = fredoka),
        titleMedium = base.titleMedium.copy(fontFamily = fredoka)
    )

    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
