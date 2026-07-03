package com.tvbox.app

import android.app.Activity
import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView

@UnstableApi
class MainActivity : Activity() {

    private lateinit var playerManager: PlayerManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val playerView = findViewById<PlayerView>(R.id.playerView)

        playerManager = PlayerManager(this)
        playerManager.initialize(playerView)

        // Em breve vamos buscar a API aqui.
        // Por enquanto pode testar com um M3U8 fixo:
        // playerManager.play("https://...")
    }

    override fun onDestroy() {
        super.onDestroy()
        playerManager.release()
    }
}