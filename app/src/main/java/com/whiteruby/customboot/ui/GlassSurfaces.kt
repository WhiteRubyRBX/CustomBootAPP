package com.whiteruby.customboot

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared frosted-glass panel inspired by Versailles.
 * Uses translucent layers and reflective edges while keeping content crisp.
 */
@Composable
internal fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val border = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (scheme.background.luminanceForGlass() > .5f) .78f else .24f),
            scheme.primary.copy(alpha = .30f),
            scheme.secondary.copy(alpha = .20f),
            scheme.onSurface.copy(alpha = .07f)
        )
    )
    Surface(
        modifier = modifier.then(if (reduceMotion) Modifier else Modifier.animateContentSize()).shadow(
            18.dp, shape,
            ambientColor = scheme.primary.copy(alpha = .10f),
            spotColor = Color.Black.copy(alpha = .12f)
        ).clip(shape),
        shape = shape,
        color = scheme.surface.copy(alpha = .82f),
        border = BorderStroke(1.dp, border),
        tonalElevation = 0.dp
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = .13f),
                            scheme.surface.copy(alpha = .02f),
                            scheme.primary.copy(alpha = .045f)
                        )
                    )
                )
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = .12f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(0f, 0f),
                        radius = 520f
                    )
                )
            )
            Column(
                Modifier.fillMaxWidth().padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

private fun Color.luminanceForGlass(): Float =
    .2126f * red + .7152f * green + .0722f * blue
