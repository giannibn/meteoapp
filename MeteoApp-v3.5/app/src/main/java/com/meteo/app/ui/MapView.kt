package com.meteo.app.ui

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Mappa web mostrata dentro l'app: o un indirizzo ([url]) oppure una pagina HTML propria ([html]).
 * Si ricarica quando cambia il contenuto.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapView(url: String, modifier: Modifier = Modifier, html: String? = null) {
    val key = html ?: url
    fun load(wv: WebView) {
        wv.tag = key
        if (html != null) wv.loadDataWithBaseURL("https://meteoapp.local/", html, "text/html", "utf-8", null)
        else wv.loadUrl(url)
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val wv = WebView(ctx)
            val s = wv.settings
            s.javaScriptEnabled = true
            s.domStorageEnabled = true
            s.mediaPlaybackRequiresUserGesture = false
            s.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            s.loadWithOverviewMode = true
            s.useWideViewPort = true
            // Windy tratta le WebView ("; wv") come browser limitati e può non disegnare la mappa.
            s.userAgentString = s.userAgentString.replace("; wv", "")
            wv.webViewClient = WebViewClient()
            wv.webChromeClient = WebChromeClient()
            load(wv)
            wv
        },
        update = { wv -> if (wv.tag != key) load(wv) }
    )
}
