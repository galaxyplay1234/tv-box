package com.tvbox.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.WindowManager
import android.view.MotionEvent
import kotlin.math.abs

class WebViewActivity : AppCompatActivity() {

private var startX = 0f
private var startY = 0f
private var menuAberto = false
		
private lateinit var overlay: View
private lateinit var channelList: RecyclerView

private lateinit var adapter: ChannelAdapter

private val apiClient = ApiClient()
private val parser = JsonParser()

    private lateinit var web: WebView
    private lateinit var loading: View

    private var playerOpened = false
		private var capturarM3u8 = true

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

				window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_webview)

        web = findViewById(R.id.web)
				web.isFocusable = false
web.isFocusableInTouchMode = false
				web.keepScreenOn = true
        loading = findViewById(R.id.loading)

			
overlay = findViewById(R.id.overlay)
channelList = findViewById(R.id.channelList)

channelList.layoutManager = LinearLayoutManager(this)

adapter = ChannelAdapter(emptyList()) { channel ->

    carregarCanal(channel)

}

channelList.adapter = adapter
channelList.translationX = -1000f

        val url = intent.getStringExtra("url") ?: ""

val abrir = intent.getStringExtra("abrir") ?: "sim"

capturarM3u8 = abrir.equals("sim", true)

        with(web.settings) {
    javaScriptEnabled = true
    domStorageEnabled = true
    databaseEnabled = true
    allowFileAccess = true
    allowContentAccess = true
    mediaPlaybackRequiresUserGesture = false
    loadsImagesAutomatically = true

    builtInZoomControls = false
    displayZoomControls = false
    setSupportZoom(false)
    useWideViewPort = false
    loadWithOverviewMode = false

    setSupportMultipleWindows(false)
javaScriptCanOpenWindowsAutomatically = false

    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
		cacheMode = WebSettings.LOAD_DEFAULT

allowFileAccessFromFileURLs = true
allowUniversalAccessFromFileURLs = true

if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
    safeBrowsingEnabled = false
}

    userAgentString =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
}

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        web.webChromeClient = object : WebChromeClient() {

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: android.os.Message?
    ): Boolean {
        return false
    }

    override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
        request.grant(request.resources)
    }

    override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
        android.util.Log.d(
            "TVBOX",
            "${message.message()} (${message.sourceId()}:${message.lineNumber()})"
        )
        return true
    }

    override fun getDefaultVideoPoster(): android.graphics.Bitmap? {
        return null
    }
}

        web.addJavascriptInterface(
            JsBridge(),
            "Android"
        )

        web.webViewClient = object : WebViewClient() {

    override fun shouldOverrideUrlLoading(
    view: WebView,
    request: WebResourceRequest
): Boolean {

    val url = request.url.toString()

    // Bloqueia intents externas
    if (
        url.startsWith("intent://") ||
        url.startsWith("market://") ||
        url.startsWith("tel:") ||
        url.startsWith("sms:") ||
        url.startsWith("mailto:")
    ) {
        return true
    }

    val currentHost = try {
        Uri.parse(web.url ?: "").host ?: ""
    } catch (_: Exception) {
        ""
    }

    val newHost = try {
        request.url.host ?: ""
    } catch (_: Exception) {
        ""
    }

    // Se tentar sair do site do player, bloqueia

if (
    currentHost.isNotEmpty() &&
    newHost.isNotEmpty() &&
    !newHost.equals(currentHost, true) &&
    !newHost.endsWith(".$currentHost", true)
) {
    return true
}

return false

}

            override fun onPageFinished(
                view: WebView,
                url: String
            ) {
                loading.visibility = View.GONE

                injectJavascript()
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): android.webkit.WebResourceResponse? {

                val mediaUrl = request.url.toString()

                if (capturarM3u8 && !playerOpened) {

                    if (
                        mediaUrl.contains(".m3u8", true) ||
                        mediaUrl.contains(".mpd", true) ||
                        mediaUrl.contains(".ts?", true) ||
mediaUrl.endsWith(".ts", true)
                    ) {

                        runOnUiThread {
                            openPlayer(mediaUrl)
                        }

                    }
                }

                return super.shouldInterceptRequest(
                    view,
                    request
                )
            }
        }



overlay.setOnClickListener {

    fecharMenu()

}


web.setOnTouchListener { _, event ->

    val areaMenu = 100 * resources.displayMetrics.density

    when (event.action) {

        MotionEvent.ACTION_DOWN -> {
            startX = event.x
            startY = event.y
        }

        MotionEvent.ACTION_MOVE -> {

            val dx = event.x - startX
            val dy = abs(event.y - startY)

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

            if (!menuAberto &&
                startX < areaMenu &&
                dx < 20 &&
                dy < 20) {

                menuAberto = true
                carregarLista()
            }
        }
    }

    // Consome apenas os toques da área esquerda.
    // Fora dela o WebView continua funcionando normalmente.
    startX < areaMenu
}

        web.loadUrl(url)
if (isTv()) {
    web.post {
        web.clearFocus()
    }
}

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

menuAberto = true

if (isTv()) {

    web.clearFocus()

    channelList.postDelayed({

        channelList.requestFocus()

        channelList.scrollToPosition(0)

        channelList.findViewHolderForAdapterPosition(0)
            ?.itemView
            ?.requestFocus()

    }, 250)
}

        }

    }.start()

}






private fun carregarCanal(channel: Channel) {

    fecharMenu()

    playerOpened = false

    // M3U8 direto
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

        finish()
        return
    }

    // Player via WebView
    capturarM3u8 = channel.abrir.equals("sim", true)

    loading.visibility = View.VISIBLE

    web.stopLoading()
    web.loadUrl("about:blank")
    web.clearHistory()

    web.postDelayed({
        web.loadUrl(channel.url)
    }, 150)
}


    inner class JsBridge {

        @JavascriptInterface
fun onVideo(url: String) {

    if (!capturarM3u8) return

    runOnUiThread {

        openPlayer(url)

    }
}
    }

    fun openPlayer(mediaUrl: String) {

			fecharMenu()

        if (playerOpened) return

        playerOpened = true

        val cookie =
            CookieManager.getInstance().getCookie(mediaUrl) ?: ""

        val referer =
            web.url ?: ""

        val ua =
            web.settings.userAgentString ?: ""

        val origin = try {

            Uri.parse(referer).scheme +
                    "://" +
                    Uri.parse(referer).host

        } catch (e: Exception) {
            ""
        }

        startActivity(

            Intent(
                this,
                PlayerActivity::class.java
            ).apply {

                putExtra("url", mediaUrl)
putExtra("cookie", cookie)
putExtra("referer", referer)
putExtra("ua", ua)
putExtra("origin", origin)

putExtra("voltarUrl", web.url)
putExtra("voltarAbrir", "nao")

            }

        )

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


    private fun injectJavascript() {

    val js = """
(function(){

    window.open = function(){
        return null;
    };

    const css = `
        .ad,
        .ads,
        .ad-overlay{
            display:none !important;
            pointer-events:none !important;
        }
    `;

    const style = document.createElement("style");
    style.textContent = css;
    document.documentElement.appendChild(style);

})();
"""

    web.evaluateJavascript(js, null)
}


private fun isTv(): Boolean {
    return packageManager.hasSystemFeature("android.software.leanback")
}


override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {

    if (isTv() &&
        event.action == android.view.KeyEvent.ACTION_DOWN &&
        event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT) {

        if (!menuAberto) {

            carregarLista()

            channelList.postDelayed({

                channelList.requestFocus()
                channelList.scrollToPosition(0)

                channelList.findViewHolderForAdapterPosition(0)
                    ?.itemView
                    ?.requestFocus()

            }, 300)

        } else {

            fecharMenu()

            web.clearFocus()
        }

        return true
    }

    return super.dispatchKeyEvent(event)
}

override fun onDestroy() {
    web.destroy()
    super.onDestroy()
}

override fun onBackPressed() {
    finishAffinity()
}
}
