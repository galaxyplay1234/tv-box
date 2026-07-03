package com.tvbox.app

import android.app.Activity
import android.os.Bundle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import kotlin.concurrent.thread

@UnstableApi
class MainActivity : Activity() {

    private lateinit var playerManager: PlayerManager
    private val apiClient = ApiClient()
    private val parser = JsonParser()
    private val extractor = Extractor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        val playerView = findViewById<PlayerView>(R.id.playerView)

        playerManager = PlayerManager(this)
        playerManager.initialize(playerView)

        carregarCanal()
    }

    private fun carregarCanal() {

        thread {

            val json = apiClient.get(Constants.API_URL)

            if (json != null) {

                val channel = parser.parse(json)

                if (channel != null) {

                    var url = channel.url

                    if (channel.tipo == "player") {
                        url = extractor.extract(url)
                    }

                    runOnUiThread {
                        playerManager.play(url)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        playerManager.release()
    }
}