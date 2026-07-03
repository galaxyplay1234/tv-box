package com.tvbox.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity

class WebViewActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private lateinit var loading: View

    private var playerOpened = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_webview)

        web = findViewById(R.id.web)
        loading = findViewById(R.id.loading)

        val url = intent.getStringExtra("url") ?: ""

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.settings.loadsImagesAutomatically = true
        web.settings.mixedContentMode =
            android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        web.webViewClient = object : WebViewClient() {

            override fun onPageFinished(view: WebView, url: String) {
                loading.visibility = View.GONE
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): android.webkit.WebResourceResponse? {

                val mediaUrl = request.url.toString()

                if (
                    !playerOpened &&
                    (
                        mediaUrl.contains(".m3u8", true) ||
                        mediaUrl.contains("__index.m3u8", true)
                    )
                ) {

                    playerOpened = true

                    runOnUiThread {

                        val cookie =
                            CookieManager.getInstance().getCookie(mediaUrl) ?: ""

                        val referer =
                            web.url ?: ""

                        val ua =
                            web.settings.userAgentString ?: ""

                        val origin =
                            try {
                                Uri.parse(referer).scheme +
                                        "://" +
                                        Uri.parse(referer).host
                            } catch (e: Exception) {
                                ""
                            }

                        startActivity(
                            Intent(
                                this@WebViewActivity,
                                PlayerActivity::class.java
                            ).apply {

                                putExtra("url", mediaUrl)
                                putExtra("cookie", cookie)
                                putExtra("referer", referer)
                                putExtra("ua", ua)
                                putExtra("origin", origin)

                            }
                        )

                        finish()
                    }
                }

                return null
            }
        }

        web.loadUrl(url)
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}