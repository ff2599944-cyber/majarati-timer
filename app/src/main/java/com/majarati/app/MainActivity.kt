package com.majarati.app

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private var foreground = false
    private var lastSecs = -1

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.webViewClient = WebViewClient()
        web.webChromeClient = WebChromeClient()
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("https://ff2599944-cyber.github.io/majaratigu/")
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        stopService(Intent(this, TimerOverlayService::class.java))
    }

    override fun onPause() {
        super.onPause()
        foreground = false
        if (lastSecs >= 0) startOverlay(lastSecs)
    }

    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun startOverlay(secs: Int) {
        if (!Settings.canDrawOverlays(this)) return
        val i = Intent(this, TimerOverlayService::class.java).putExtra("secs", secs)
        ContextCompat.startForegroundService(this, i)
    }

    inner class Bridge {
        @JavascriptInterface
        fun setTimer(secs: Int) {
            lastSecs = secs
            if (!foreground) startOverlay(secs)
        }

        @JavascriptInterface
        fun stopTimer() {
            lastSecs = -1
            stopService(Intent(this@MainActivity, TimerOverlayService::class.java))
        }
    }
}
