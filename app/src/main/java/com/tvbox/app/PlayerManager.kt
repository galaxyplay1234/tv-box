package com.tvbox.app

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class PlayerManager(private val context: Context) {

    private var player: ExoPlayer? = null

    fun initialize(playerView: PlayerView) {
        player = ExoPlayer.Builder(context).build()
        playerView.player = player
    }

    fun play(url: String) {
        player?.apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = true
        }
    }

    fun release() {
        player?.release()
        player = null
    }
}