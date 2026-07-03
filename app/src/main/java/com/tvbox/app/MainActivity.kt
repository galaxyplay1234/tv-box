package com.tvbox.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val apiClient = ApiClient()
    private val parser = JsonParser()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        carregarCanal()
    }

    private fun carregarCanal() {

        thread {

            val json = apiClient.get(
                Constants.API_URL + "?t=" + System.currentTimeMillis()
            )

            if (json == null) {
                finish()
                return@thread
            }

            val channels = parser.parse(json)

            if (channels.isEmpty()) {
                finish()
                return@thread
            }

            // Guarda a lista para usar no menu lateral
            ChannelManager.channels = channels

            val channel = channels.first()

            runOnUiThread {

                when (channel.tipo.lowercase()) {

                    "m3u8" -> {

                        startActivity(
                            Intent(this, PlayerActivity::class.java).apply {
                                putExtra("url", channel.url)
                            }
                        )

                        finish()
                    }

                    "player" -> {

                        startActivity(
                            Intent(this, WebViewActivity::class.java).apply {
                                putExtra("url", channel.url)
                                putExtra("abrir", channel.abrir)
                            }
                        )

                        finish()
                    }

                    else -> finish()
                }
            }
        }
    }
}