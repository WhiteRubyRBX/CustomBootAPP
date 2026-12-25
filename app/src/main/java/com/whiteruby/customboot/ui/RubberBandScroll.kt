package com.whiteruby.customboot

import com.whiteruby.customboot.ui.theme.LocalReduceMotion

import androidx.compose.animation.core.Animatable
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
 * A compact edge response: follows the drag with resistance and settles quickly.
 * The translation is read in the graphics layer so scrolling does not recompose
 * the full list on every pointer movement.
 */
internal fun Modifier.rubberBandOverscroll(
    maxStretch: androidx.compose.ui.unit.Dp = 46.dp,
    resistance: Float = 0.17f
): Modifier = composed {
    if (LocalReduceMotion.current) {
        this
    } else {
        val maxStretchPx = with(LocalDensity.current) { maxStretch.toPx() }
        var translationY by remember { mutableFloatStateOf(0f) }
        val settle = remember { Animatable(0f) }

        val connection = remember(maxStretchPx, resistance) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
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
                    if (available.y != 0f) {
                        translationY = (translationY + available.y * resistance)
                            .coerceIn(-maxStretchPx, maxStretchPx)
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: Velocity,
                    available: Velocity
                ): Velocity {
                    val start = translationY
                    if (start != 0f) {
                        settle.snapTo(start)
                        settle.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 1_050f
                            )
                        ) {
                            translationY = value
                        }
                        translationY = 0f
                    }
                    return if (start != 0f) Velocity(0f, available.y) else Velocity.Zero
                }
            }
        }

        this
            .nestedScroll(connection)
            .graphicsLayer { this.translationY = translationY }
    }
}
