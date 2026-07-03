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

class WebViewActivity : AppCompatActivity() {

		private lateinit var btnMenu: View
private lateinit var overlay: View
private lateinit var channelList: RecyclerView

private lateinit var adapter: ChannelAdapter

private val apiClient = ApiClient()
private val parser = JsonParser()

    private lateinit var web: WebView
    private lateinit var loading: View

    private var playerOpened = false
		private var capturarM3u8 = true
		
private var ultimaPlaylist = ""
private var abrirRunnable: Runnable? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_webview)

        web = findViewById(R.id.web)
        loading = findViewById(R.id.loading)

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

    override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {

        runOnUiThread {

            request?.grant(request.resources)

        }

    }

    override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {

        return true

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

        val uri = request.url
        val url = uri.toString()

        if (
            url.startsWith("intent://") ||
            url.startsWith("market://") ||
            url.startsWith("mailto:") ||
            url.startsWith("tel:") ||
            url.startsWith("sms:")
        ) {

            return try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                true
            } catch (_: Exception) {
                true
            }
        }

        if (
            url.startsWith("blob:") ||
            url.startsWith("data:") ||
            url == "about:blank"
        ) {
            return false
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

    val url = request.url.toString()

    if (!capturarM3u8 || playerOpened) {
        return super.shouldInterceptRequest(view, request)
    }

    val lower = url.lowercase()

    val ehPlaylist =
        lower.contains(".m3u8") ||
        lower.contains(".m3u8?") ||
        lower.contains(".m3u8&") ||
        lower.contains("__index.m3u8") ||
        lower.contains(".mpd")

    if (ehPlaylist) {

        ultimaPlaylist = url

        abrirRunnable?.let {
            web.removeCallbacks(it)
        }

        abrirRunnable = Runnable {

            if (!playerOpened && ultimaPlaylist.isNotEmpty()) {

                playerOpened = true

                openPlayer(ultimaPlaylist)

            }

        }

        web.postDelayed(abrirRunnable!!, 400)

    }

    return super.shouldInterceptRequest(view, request)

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

window.close = function(){};

Object.defineProperty(window, "opener", {
    get: function(){
        return null;
    }
});


if(window.__TVBOX__) return;
window.__TVBOX__=true;

function send(u){

 if(!u) return;

 try{

   u=u.toString();

   if(
      u.indexOf(".m3u8")!=-1 ||
u.indexOf("__index.m3u8")!=-1 ||
u.indexOf(".mpd")!=-1
   ){

      Android.onVideo(u);

   }

 }catch(e){}

}

function scan(obj){

 try{

   if(!obj) return;

   if(typeof obj==="string"){

      send(obj);

      var r=obj.match(/https?:\/\/[^'" ]+/g);

      if(r){

         r.forEach(send);

      }

   }

 }catch(e){}

}

var oldFetch=window.fetch;

window.fetch=function(){

   return oldFetch.apply(this,arguments).then(function(resp){

      try{

          send(resp.url);

      }catch(e){}

      try{

         resp.clone().text().then(scan);

      }catch(e){}

      return resp;

   });

};

var open=XMLHttpRequest.prototype.open;

XMLHttpRequest.prototype.open=function(){

   this._url=arguments[1];

   return open.apply(this,arguments);

};

var sendOld=XMLHttpRequest.prototype.send;

XMLHttpRequest.prototype.send=function(){

   this.addEventListener("readystatechange",()=>{

      try{

          send(this.responseURL);

      }catch(e){}

      try{

         if(this.readyState==4){

            scan(this.responseText);

         }

      }catch(e){}

   });

   return sendOld.apply(this,arguments);

};

var src=HTMLMediaElement.prototype;

var desc=Object.getOwnPropertyDescriptor(src,"src");

if(desc){

Object.defineProperty(src,"src",{

set:function(v){

 send(v);

 desc.set.call(this,v);

},

get:desc.get

});

}

var append=Element.prototype.appendChild;

Element.prototype.appendChild=function(el){

 try{

   if(el){

      if(el.src) send(el.src);

      if(el.href) send(el.href);

   }

 }catch(e){}

 return append.call(this,el);

};

setInterval(function(){

 try{

   document.querySelectorAll("video").forEach(function(v){

      if(v.src) send(v.src);

      if(v.currentSrc) send(v.currentSrc);

   });

 }catch(e){}

},500);

setInterval(function(){

 try{

    if(window.player){

       if(window.player.options){

          send(window.player.options.source);

       }

    }

 }catch(e){}

},500);

setInterval(function(){

 try{

    if(window.Clappr){

        var old=Clappr.Player;

        Clappr.Player=function(o){

            try{

               send(o.source);

               send(o.src);

            }catch(e){}

            return new old(o);

        }

    }

 }catch(e){}

},500);

setInterval(function(){

 try{

    if(window.Hls){

       var oldLoad=Hls.prototype.loadSource;

       if(!Hls.prototype.__patched){

          Hls.prototype.__patched=true;

          Hls.prototype.loadSource=function(u){

             send(u);

             return oldLoad.call(this,u);

          };

       }

    }

}catch(e){}

},500);

document.addEventListener("click", function(e){

    var el = e.target;

    while(el && el.tagName !== "A"){
        el = el.parentElement;
    }

    if(!el) return;

    var href = el.href || "";

    if(!href) return;

    try{

        var current = location.host;
        var target = new URL(href, location.href).host;

        if(current !== target){

            e.preventDefault();
            e.stopImmediatePropagation();
            e.stopPropagation();

            return false;

        }

    }catch(err){}

}, true);

document.querySelectorAll("a[target='_blank']").forEach(function(a){
    a.removeAttribute("target");
});

new MutationObserver(function(){

    document.querySelectorAll("a[target='_blank']").forEach(function(a){
        a.removeAttribute("target");
    });

}).observe(document.documentElement,{
    childList:true,
    subtree:true
});

})();
"""

    web.evaluateJavascript(js, null)

}

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
