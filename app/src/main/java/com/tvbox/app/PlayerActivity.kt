package com.tvbox.app

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import android.content.Intent
import android.view.WindowManager

class PlayerActivity : AppCompatActivity() {

    private var voltarUrl = ""
		private var voltarAbrir = "nao"

		private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

				window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_player)
				voltarUrl = intent.getStringExtra("voltarUrl") ?: ""
				voltarAbrir = intent.getStringExtra("voltarAbrir") ?: "nao"

        playerView = findViewById(R.id.playerView)
				playerView.keepScreenOn = true

        iniciarPlayer()
    }

    private fun iniciarPlayer() {

        val url = intent.getStringExtra("url") ?: return

        val referer = intent.getStringExtra("referer")
        val cookie = intent.getStringExtra("cookie")
        val ua = intent.getStringExtra("ua")
        val origin = intent.getStringExtra("origin")

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)

        if (!ua.isNullOrEmpty()) {
            httpFactory.setUserAgent(ua)
        }

        val headers = HashMap<String, String>()

        if (!referer.isNullOrEmpty())
            headers["Referer"] = referer

        if (!cookie.isNullOrEmpty())
            headers["Cookie"] = cookie

        if (!ua.isNullOrEmpty())
            headers["User-Agent"] = ua

        if (!origin.isNullOrEmpty())
            headers["Origin"] = origin

        httpFactory.setDefaultRequestProperties(headers)

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(httpFactory)
            )
            .build()

        playerView.player = player

        val mediaItem = MediaItem.fromUri(Uri.parse(url))

        player!!.setMediaItem(mediaItem)
        player!!.prepare()
        player!!.play()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }


		override fun onBackPressed() {

    player?.release()
    player = null

    startActivity(
        Intent(this, WebViewActivity::class.java).apply {
            putExtra("url", voltarUrl)
            putExtra("abrir", voltarAbrir)
        }
    )

    finish()
		}
}