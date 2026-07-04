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
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.LinearLayoutManager
import android.view.MotionEvent
import kotlin.math.abs
import android.view.KeyEvent

class PlayerActivity : AppCompatActivity() {

		
private lateinit var overlay: View
private lateinit var channelList: RecyclerView

private lateinit var adapter: ChannelAdapter

private val apiClient = ApiClient()
private val parser = JsonParser()


    private var voltarUrl = ""
		private var voltarAbrir = "nao"

		private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private var startX = 0f
private var startY = 0f
private var menuAberto = false

    override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

    setContentView(R.layout.activity_player)

    voltarUrl = intent.getStringExtra("voltarUrl") ?: ""
    voltarAbrir = intent.getStringExtra("voltarAbrir") ?: "nao"

    playerView = findViewById(R.id.playerView)
    playerView.keepScreenOn = true

    // MENU LATERAL
    
    overlay = findViewById(R.id.overlay)
    channelList = findViewById(R.id.channelList)

    channelList.layoutManager = LinearLayoutManager(this)

    adapter = ChannelAdapter(emptyList()) { channel ->
        carregarCanal(channel)
    }

    channelList.adapter = adapter
    channelList.translationX = -1000f

    

    overlay.setOnClickListener {
        fecharMenu()
    }

playerView.setOnTouchListener { _, event ->

    val areaMenu = 100 * resources.displayMetrics.density

    when (event.action) {

        MotionEvent.ACTION_DOWN -> {
            startX = event.x
            startY = event.y
        }

        MotionEvent.ACTION_MOVE -> {

            val dx = event.x - startX
            val dy = abs(event.y - startY)

            // Arrastar da esquerda abre o menu
            if (!menuAberto &&
                startX < areaMenu &&
                dx > 120 &&
                dy < 80) {

                menuAberto = true

                carregarLista()

     
            }
        }

        MotionEvent.ACTION_UP -> {

            val dx = abs(event.x - startX)
            val dy = abs(event.y - startY)

            // Toque na lateral esquerda abre o menu
if (!menuAberto &&
    startX < areaMenu &&
    dx < 20 &&
    dy < 20) {

    menuAberto = true
    carregarLista()
}
        }
    }

    // Consome apenas os toques na área do menu
    startX < areaMenu
}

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

    finishAffinity()
}

private fun isTv(): Boolean {
    return packageManager.hasSystemFeature("android.software.leanback")
}


override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {

    if (isTv() && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {

        if (!menuAberto) {

            carregarLista()

        } else {

            fecharMenu()

            playerView.requestFocus()

        }

        return true
    }

    return super.onKeyDown(keyCode, event)
}


private fun carregarLista() {

    Thread {

        val json = apiClient.get(
            Constants.API_URL + "?t=" + System.currentTimeMillis()
        )

        if (json == null) return@Thread

        val canais = parser.parse(json)

        runOnUiThread {

    adapter.update(canais)

    overlay.visibility = View.VISIBLE
    channelList.visibility = View.VISIBLE

    channelList.animate()
        .translationX(0f)
        .setDuration(220)
        .start()

    if (isTv()) {

        channelList.post {

            channelList.requestFocus()
            channelList.scrollToPosition(0)

            channelList.findViewHolderForAdapterPosition(0)
                ?.itemView
                ?.requestFocus()
        }
    }

    menuAberto = true
}

    }.start()
}


private fun carregarCanal(channel: Channel) {

    fecharMenu()

    player?.release()
    player = null

    if (channel.tipo.equals("m3u8", true)) {

        startActivity(
            Intent(this, PlayerActivity::class.java).apply {

                putExtra("url", channel.url)
                putExtra("cookie", "")
                putExtra("referer", "")
                putExtra("ua", "")
                putExtra("origin", "")

                putExtra("voltarUrl", "")
                putExtra("voltarAbrir", "nao")
            }
        )

    } else {

        startActivity(
            Intent(this, WebViewActivity::class.java).apply {

                putExtra("url", channel.url)
                putExtra("abrir", channel.abrir)

            }
        )

    }

    finish()
}



private fun fecharMenu() {

    channelList.animate()
        .translationX(-channelList.width.toFloat())
        .setDuration(220)
        .withEndAction {

            channelList.visibility = View.GONE
            overlay.visibility = View.GONE

            
						menuAberto = false
        }
        .start()
}


}