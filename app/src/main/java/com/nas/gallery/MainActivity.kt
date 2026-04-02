package com.nas.gallery

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.*
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity

private const val URL_LOCAL = "http://192.168.50.100"
private const val URL_REMOTE = "https://qianxun001.top:666"

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var connectivityManager: ConnectivityManager

    private var lastNetworkHost = ""
    private var isNetworkChangePending = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread { scheduleNetworkCheck() }
        }

        override fun onLost(network: Network) {
            runOnUiThread { scheduleNetworkCheck() }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            runOnUiThread { scheduleNetworkCheck() }
        }
    }

    private fun scheduleNetworkCheck() {
        if (isNetworkChangePending) return
        isNetworkChangePending = true
        webView.postDelayed({
            isNetworkChangePending = false
            val targetUrl = getBaseUrl()
            val targetHost = Uri.parse(targetUrl).host ?: return@postDelayed
            if (targetHost != lastNetworkHost) {
                lastNetworkHost = targetHost
                webView.loadUrl(targetUrl)
            }
        }, 500)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)

        // 硬件加速
        window.setFlags(
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )

        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        // WebView 配置
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            allowFileAccess = false
            cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        }

        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = true

        // WebView 客户端
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url ?: return false
                val scheme = url.scheme?.lowercase() ?: ""

                return when {
                    scheme == "http" || scheme == "https" -> {
                        val host = url.host ?: ""
                        if (host == Uri.parse(URL_LOCAL).host || host == Uri.parse(URL_REMOTE).host) {
                            false
                        } else {
                            startActivity(Intent(Intent.ACTION_VIEW, url))
                            true
                        }
                    }
                    scheme == "mailto" || scheme == "tel" -> {
                        startActivity(Intent(Intent.ACTION_VIEW, url))
                        true
                    }
                    else -> {
                        startActivity(Intent(Intent.ACTION_VIEW, url))
                        true
                    }
                }
            }
        }

        // WebChromeClient：驱动线性进度条
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress == 100) View.GONE else View.VISIBLE
            }
        }

        // 注册网络回调
        connectivityManager.registerDefaultNetworkCallback(networkCallback)

        lastNetworkHost = Uri.parse(getBaseUrl()).host ?: ""
        webView.loadUrl(getBaseUrl())

        // 右划返回：从左边缘80px内开始，向右滑动超过100px → 返回
        var startX = 0f
        webView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (event.x < 80) startX = event.x
                    false
                }
                MotionEvent.ACTION_UP -> {
                    if (startX in 1f..79f && event.x - startX > 100) {
                        finish()
                        true
                    } else {
                        startX = 0f
                        false
                    }
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onPause() {
        webView.onPause()
        super.onPause()
    }

    private fun getBaseUrl(): String = if (isLanNetwork()) URL_LOCAL else URL_REMOTE

    private fun isLanNetwork(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    override fun onDestroy() {
        connectivityManager.unregisterNetworkCallback(networkCallback)
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}
