package com.whiteruby.customboot

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * One decoder and one PlayerView attachment at a time. The feed may contain nine
 * cards, but it must never allocate nine independent ExoPlayer instances.
 */
internal class VideoPlaybackRegistry(context: Context, posts: List<ExamplePost>) {
    private val appContext = context.applicationContext
    private val videoUris = posts.associate { post ->
        post.id to Uri.parse("android.resource://${appContext.packageName}/${post.videoRes}")
    }
    private val exoPlayer = ExoPlayer.Builder(appContext).build().apply {
        volume = 0f
        repeatMode = Player.REPEAT_MODE_ONE
        playWhenReady = false
    }
    private val visibleFractions = mutableMapOf<Int, Float>()
    var activePostId by mutableIntStateOf(-1)
        private set
    private var foreground = true
    private var released = false

    fun player(id: Int): ExoPlayer {
        check(id in videoUris) { "No video registered for post $id" }
        return exoPlayer
    }

    fun setVisible(id: Int, visibleFraction: Float) {
        if (released || id !in videoUris) return
        if (visibleFraction > 0f) visibleFractions[id] = visibleFraction.coerceIn(0f, 1f)
        else visibleFractions.remove(id)
        val nextId = visibleFractions.maxByOrNull { it.value }?.key ?: -1
        if (nextId != activePostId) {
            activePostId = nextId
            if (nextId >= 0) {
                exoPlayer.setMediaItem(MediaItem.fromUri(videoUris.getValue(nextId)))
                exoPlayer.prepare()
            } else {
                exoPlayer.pause()
            }
        }
        syncPlayback()
    }

    fun setForeground(value: Boolean) {
        if (released) return
        foreground = value
        syncPlayback()
    }

    private fun syncPlayback() {
        exoPlayer.playWhenReady = !released && foreground && activePostId >= 0
    }

    fun release() {
        if (released) return
        released = true
        visibleFractions.clear()
        activePostId = -1
        exoPlayer.release()
    }
}
