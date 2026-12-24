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

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MascotImage(
    @DrawableRes resourceId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center
) {
    val context = LocalContext.current
    val bitmap = produceState<Bitmap?>(initialValue = null, resourceId) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(context.resources, resourceId)?.let { source ->
                if (resourceId == R.drawable.mascote_sem_fundo) source
                else removeMascotBackdrop(source, resourceId == R.drawable.mascote_normal)
            }
        }
    }.value
    if (bitmap != null) {
        Image(bitmap = bitmap.asImageBitmap(), contentDescription = contentDescription,
            modifier = modifier, contentScale = contentScale, alignment = alignment)
    }
}

private fun removeMascotBackdrop(source: Bitmap, normal: Boolean): Bitmap {
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val visited = BooleanArray(pixels.size)
    val queue = IntArray(pixels.size)
    var head = 0
    var tail = 0
    fun isBackdrop(color: Int): Boolean {
        val red = (color shr 16) and 0xFF
        val green = (color shr 8) and 0xFF
        val blue = color and 0xFF
        return if (normal) red > 105 && green in 24..210 && blue < 130 && red - green > 26
        else red > 145 && green > 125 && blue < 225 && red - blue > 18 && green - blue > 12
    }
    fun enqueue(index: Int) {
        if (!visited[index] && isBackdrop(pixels[index])) {
            visited[index] = true
            queue[tail++] = index
        }
    }
    for (x in 0 until width) { enqueue(x); enqueue((height - 1) * width + x) }
    for (y in 0 until height) { enqueue(y * width); enqueue(y * width + width - 1) }
    while (head < tail) {
        val index = queue[head++]
        pixels[index] = pixels[index] and 0x00FFFFFF
        val x = index % width
        val y = index / width
        if (x > 0) enqueue(index - 1)
        if (x + 1 < width) enqueue(index + 1)
        if (y > 0) enqueue(index - width)
        if (y + 1 < height) enqueue(index + width)
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
        setPixels(pixels, 0, width, 0, 0, width, height)
    }.also { source.recycle() }
}