package com.sky.xboxcloudpc

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private var pcMode = true

    private val pcUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 15; POCO M6 Pro 5G) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

    // Common third-party ad/tracker domains blocked cleanly without touching Xbox auth/stream
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "ads.microsoft.com",
        "bat.bing.com",
        "adnxs.com",
        "taboola.com",
        "outbrain.com",
        "scorecardresearch.com"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableImmersiveFullscreen()

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#FF0E0E10"))
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.parseColor("#FF0E0E10"))
            isFocusable = true
            isFocusableInTouchMode = true
        }

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                (3 * resources.displayMetrics.density).toInt(),
                Gravity.TOP
            )
        }

        // Discreet floating Xbox Guide Pill (top-left, translucent)
        val d = resources.displayMetrics.density
        val guideBtn = TextView(this).apply {
            text = "XBOX"
            setTextColor(Color.WHITE)
            textSize = 10.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            alpha = 0.55f
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC107C10"))
                cornerRadius = 16f * d
                setStroke((1 * d).toInt(), Color.parseColor("#66FFFFFF"))
            }
            setPadding((12 * d).toInt(), (5 * d).toInt(), (12 * d).toInt(), (5 * d).toInt())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.START
            ).apply {
                topMargin = (8 * d).toInt()
                marginStart = (10 * d).toInt()
            }
            setOnClickListener { showXboxGuideMenu() }
        }

        root.addView(webView)
        root.addView(progressBar)
        root.addView(guideBtn)
        setContentView(root)

        configureWebView()
        webView.loadUrl("https://www.xbox.com/play")
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(webView, true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = if (pcMode) pcUserAgent else mobileUserAgent
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                // Allow WebRTC audio/controller permissions needed for Xbox Cloud Gaming
                request?.grant(request.resources)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val host = request?.url?.host?.lowercase() ?: return null
                if (blockedHosts.any { host == it || host.endsWith(".$it") }) {
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                enableImmersiveFullscreen()
            }
        }
    }

    private fun showXboxGuideMenu() {
        val modeLabel = if (pcMode) "Switch to Mobile 720p Stream" else "Switch to PC 1080p Stream (Active)"
        val options = arrayOf(
            "Home (Xbox Cloud Gaming)",
            "Reload Stream",
            modeLabel,
            "Re-apply Fullscreen",
            "Exit Xbox Cloud PC"
        )
        AlertDialog.Builder(this)
            .setTitle("Xbox Cloud PC Menu")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> webView.loadUrl("https://www.xbox.com/play")
                    1 -> webView.reload()
                    2 -> {
                        pcMode = !pcMode
                        webView.settings.userAgentString = if (pcMode) pcUserAgent else mobileUserAgent
                        Toast.makeText(
                            this,
                            if (pcMode) "PC 1080p Mode Enabled" else "Mobile 720p Mode Enabled",
                            Toast.LENGTH_SHORT
                        ).show()
                        webView.reload()
                    }
                    3 -> enableImmersiveFullscreen()
                    4 -> finish()
                }
            }
            .show()
    }

    private fun enableImmersiveFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            showXboxGuideMenu()
        }
    }
}
