package com.whiteruby.customboot

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

internal class VideoPlaybackRegistry(context: Context, posts: List<ExamplePost>) {
    private val players: Map<Int, ExoPlayer>
    private val visibleIds = mutableSetOf<Int>()
    private val preparedIds = mutableSetOf<Int>()
    private var foreground = true
    private var released = false

    init {
        val appContext = context.applicationContext
        players = posts.associate { post ->
            val uri = Uri.parse("android.resource://${appContext.packageName}/${post.videoRes}")
            post.id to ExoPlayer.Builder(appContext).build().apply {
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri))
                playWhenReady = false
            }
        }
    }

    fun player(id: Int): ExoPlayer = checkNotNull(players[id]) {
        "No video player registered for example $id"
    }

    fun setVisible(id: Int, visible: Boolean) {
        if (released) return
        if (visible) {
            visibleIds.add(id)
            if (preparedIds.add(id)) player(id).prepare()
        } else {
            visibleIds.remove(id)
        }
        syncPlayback()
    }

    fun setForeground(value: Boolean) {
        if (released) return
        foreground = value
        syncPlayback()
    }

    private fun syncPlayback() {
        players.forEach { (id, player) ->
            player.playWhenReady = foreground && id in visibleIds
        }
    }

    fun release() {
        if (released) return
        released = true
        visibleIds.clear()
        players.values.forEach { it.release() }
    }
}