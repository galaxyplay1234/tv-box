package com.tvbox.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import kotlin.concurrent.thread
import android.view.WindowManager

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

            val json = apiClient.get(Constants.API_URL)

            if (json == null) {
                finish()
                return@thread
            }

            val channel = parser.parse(json)

            if (channel == null) {
                finish()
                return@thread
            }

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
                            }
                        )

                        finish()
                    }

                    else -> {
                        finish()
                    }
                }
            }
        }
    }
}