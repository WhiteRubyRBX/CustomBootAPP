package com.whiteruby.customboot

import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlin.math.min

/**
 * Adds a damped, edge rubber-band response to a vertical scroll container.
 *
 * The content follows an over-scroll gesture with resistance, then settles back
 * using a spring. Both the top and bottom boundaries respond consistently.
 * Respect the app's reduced-motion preference.
 */
internal fun Modifier.rubberBandOverscroll(
    maxStretch: androidx.compose.ui.unit.Dp = 58.dp,
    resistance: Float = 0.2f
): Modifier = composed {
    if (LocalReduceMotion.current) {
        this
    } else {
        val maxStretchPx = with(LocalDensity.current) { maxStretch.toPx() }
        var translationY by remember { mutableFloatStateOf(0f) }

        val connection = remember(maxStretchPx, resistance) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    // When the finger moves down again, first release the stored stretch.
                    if (translationY < 0f && available.y > 0f) {
                        val consumedY = min(available.y, -translationY)
                        translationY = (translationY + consumedY).coerceAtMost(0f)
                        return Offset(0f, consumedY)
                    }
                    if (translationY > 0f && available.y < 0f) {
                        val consumedY = maxOf(available.y, -translationY)
                        translationY = (translationY + consumedY).coerceAtLeast(0f)
                        return Offset(0f, consumedY)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    // Unconsumed scroll means either the top or bottom boundary was reached.
                    if (available.y != 0f) {
                        translationY = (translationY + available.y * resistance)
                            .coerceIn(-maxStretchPx, maxStretchPx)
                        // Consume overscroll here so the platform effect does not
                        // add a second stretch on top of this spring response.
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: Velocity,
                    available: Velocity
                ): Velocity {
                    val hadStretch = translationY != 0f
                    if (hadStretch) {
                        Animatable(translationY).animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.48f,
                                stiffness = Spring.StiffnessMedium
                            )
                        ) {
                            translationY = value
                        }
                    }
                    return if (hadStretch) Velocity(0f, available.y) else Velocity.Zero
                }
            }
        }

        this
            .nestedScroll(connection)
            .graphicsLayer { this.translationY = translationY }
    }
}
