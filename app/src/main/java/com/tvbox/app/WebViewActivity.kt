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
import android.graphics.Bitmap

class WebViewActivity : AppCompatActivity() {

		private lateinit var btnMenu: View
private lateinit var overlay: View
private lateinit var channelList: RecyclerView

private lateinit var adapter: ChannelAdapter

private val apiClient = ApiClient()
private val parser = JsonParser()

    private lateinit var web: WebView
    private lateinit var loading: View

private lateinit var logView: android.widget.TextView

private fun log(msg: String) {
    runOnUiThread {
        android.util.Log.d("TVBOX", msg)

        if (::logView.isInitialized) {
            logView.append(msg + "\n")

            if (logView.lineCount > 25) {
                logView.text = logView.text.takeLast(4000)
            }
        }
    }
}

    private var playerOpened = false
		private var capturarM3u8 = true

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_webview)

        web = findViewById(R.id.web)
        loading = findViewById(R.id.loading)


logView = android.widget.TextView(this).apply {
    setBackgroundColor(0xCC000000.toInt())
    setTextColor(android.graphics.Color.GREEN)
    textSize = 10f
    setPadding(8,8,8,8)
}

addContentView(
    logView,
    android.widget.FrameLayout.LayoutParams(
        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
        400,
        android.view.Gravity.BOTTOM
    )
)

			btnMenu = findViewById(R.id.btnMenu)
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

    log("JS -> ${message.message()}")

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

    log("PAGE FINISHED")
    log(url)

    loading.visibility = View.GONE

    injectJavascript()
}

override fun onPageStarted(
    view: WebView?,
    url: String?,
    favicon: android.graphics.Bitmap?
) {
    super.onPageStarted(view, url, favicon)

    log("PAGE START")
    log(url ?: "")
}


override fun onReceivedError(
    view: WebView,
    request: WebResourceRequest,
    error: android.webkit.WebResourceError
) {

    log("ERROR")
    log(error.description.toString())
}



override fun onReceivedHttpError(
    view: WebView,
    request: WebResourceRequest,
    errorResponse: android.webkit.WebResourceResponse
) {

    log("HTTP ${errorResponse.statusCode}")
    log(request.url.toString())
}



override fun onReceivedSslError(
    view: WebView,
    handler: android.webkit.SslErrorHandler,
    error: android.net.http.SslError
) {

    log("SSL ERROR")
    log(error.toString())

    handler.proceed()
}


            override fun shouldInterceptRequest(
						
                view: WebView,
                request: WebResourceRequest
            ): android.webkit.WebResourceResponse? {

							log("REQ -> ${request.url}")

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

btnMenu.setOnClickListener {

    carregarLista()

    btnMenu.animate()
        .alpha(0f)
        .setDuration(150)
        .withEndAction {
            btnMenu.visibility = View.GONE
        }
        .start()

}

overlay.setOnClickListener {

    fecharMenu()

}

        web.loadUrl(url)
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

        }

    }.start()

}






private fun carregarCanal(channel: Channel) {

    fecharMenu()

    playerOpened = false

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

            btnMenu.visibility = View.VISIBLE

            btnMenu.alpha = 0f

            btnMenu.animate()
                .alpha(1f)
                .setDuration(150)
                .start()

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

override fun onDestroy() {
    web.destroy()
    super.onDestroy()
}
}
