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

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Prepares every feed video as soon as the signed-in feed is created.
 * Visibility controls playback only: players and their media items remain loaded
 * while cards are off-screen, and resume without rebuilding the player.
 */
internal class VideoPlaybackRegistry(context: Context, posts: List<ExamplePost>) {
    private val appContext = context.applicationContext
    private val players: Map<Int, ExoPlayer> = posts.associate { post ->
        val uri = Uri.parse("android.resource://${appContext.packageName}/${post.videoRes}")
        post.id to ExoPlayer.Builder(appContext).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = false
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    private val visibleFractions = mutableMapOf<Int, Float>()
    private var foreground = true
    private var released = false

    fun player(id: Int): ExoPlayer =
        checkNotNull(players[id]) { "No video registered for post $id" }

    fun setVisible(id: Int, visibleFraction: Float) {
        if (released || id !in players) return
        if (visibleFraction > 0f) visibleFractions[id] = visibleFraction.coerceIn(0f, 1f)
        else visibleFractions.remove(id)
        syncPlayback()
    }

    fun setForeground(value: Boolean) {
        if (released) return
        foreground = value
        syncPlayback()
    }

    private fun syncPlayback() {
        if (released) return
        players.forEach { (id, player) ->
            val shouldPlay = foreground && (visibleFractions[id] ?: 0f) > 0f
            player.playWhenReady = shouldPlay
            if (!shouldPlay && player.isPlaying) player.pause()
        }
    }

    fun release() {
        if (released) return
        released = true
        visibleFractions.clear()
        players.values.forEach { player ->
            player.playWhenReady = false
            player.release()
        }
    }
}
