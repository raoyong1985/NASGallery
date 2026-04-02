package com.nas.gallery

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.*
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

private const val URL_LOCAL = "http://192.168.50.100"
private const val URL_REMOTE = "https://qianxun001.top:666"

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var connectivityManager: ConnectivityManager

    private var isErrorShowing = false
    private var lastNetworkHost = ""

    // 网络变化监听
    private val networkReceiver = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            runOnUiThread { handleNetworkChange() }
        }

        override fun onLost(network: Network) {
            runOnUiThread { handleNetworkChange() }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            runOnUiThread { handleNetworkChange() }
        }
    }

    private fun handleNetworkChange() {
        val targetUrl = getBaseUrl()
        val targetHost = Uri.parse(targetUrl).host ?: return
        if (targetHost != lastNetworkHost) {
            lastNetworkHost = targetHost
            isErrorShowing = false
            webView.loadUrl(targetUrl)
        }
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
            cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK  // 缓存优化
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        }

        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = true

        // JS 接口
        webView.addJavascriptInterface(object : Any() {
            @JavascriptInterface
            fun retry() {
                runOnUiThread {
                    isErrorShowing = false
                    webView.setBackgroundColor(0xFF0F0F0F.toInt())
                    webView.loadUrl(getBaseUrl())
                }
            }
        }, "Android")

        // WebView 客户端
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!isErrorShowing) progressBar.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) showErrorPage()
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                if (request?.isForMainFrame == true) showErrorPage()
            }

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
                if (newProgress == 100) {
                    progressBar.visibility = View.GONE
                } else {
                    progressBar.visibility = View.VISIBLE
                }
            }
        }

        // 注册网络回调
        connectivityManager.registerDefaultNetworkCallback(networkReceiver)

        lastNetworkHost = Uri.parse(getBaseUrl()).host ?: ""
        webView.loadUrl(getBaseUrl())

        // 右划返回（从左边缘80px内开始，向右滑动超过100px → 返回）
        var startX = 0f
        webView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (event.x < 80) startX = event.x
                    false
                }
                MotionEvent.ACTION_UP -> {
                    if (startX in 1f..79f && event.x - startX > 100 && !webView.canGoBack()) {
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

        // 返回键处理
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isErrorShowing) {
                    finish()
                } else if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun showErrorPage() {
        progressBar.visibility = View.GONE
        isErrorShowing = true
        webView.setBackgroundColor(0xFF0F0F0F.toInt())
        webView.loadDataWithBaseURL(
            null,
            """
            <!DOCTYPE html>
            <html>
            <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
            * { margin: 0; padding: 0; box-sizing: border-box; }
            body {
                font-family: -apple-system, 'Helvetica Neue', 'PingFang SC', sans-serif;
                background: #0F0F0F; color: #E0E0E0;
                display: flex; flex-direction: column; align-items: center;
                justify-content: center; min-height: 100vh; padding: 24px; text-align: center;
            }
            .icon { width: 80px; height: 80px; margin-bottom: 24px; opacity: 0.4; }
            .title { font-size: 18px; font-weight: 600; color: #FFFFFF; margin-bottom: 8px; }
            .subtitle { font-size: 14px; color: #888888; margin-bottom: 40px; line-height: 1.5; }
            .btn {
                display: inline-block; padding: 12px 48px; border: none; border-radius: 24px;
                background: linear-gradient(135deg, #2d87f0, #1a6dd1); color: #FFFFFF;
                font-size: 15px; font-weight: 500; cursor: pointer;
                box-shadow: 0 4px 16px rgba(45, 135, 240, 0.3);
                transition: transform 0.15s ease, box-shadow 0.15s ease;
            }
            .btn:active { transform: scale(0.96); }
            .footer { position: fixed; bottom: 24px; font-size: 12px; color: #444444; }
            </style>
            </head>
            <body>
            <div class="icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="#2d87f0" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="10"/>
                <line x1="8" y1="12" x2="16" y2="12"/>
                <line x1="12" y1="8" x2="12" y2="16"/>
                </svg>
            </div>
            <div class="title">无法连接到服务器</div>
            <div class="subtitle">请检查网络连接或稍后重试</div>
            <button class="btn" onclick="Android.retry()">重新连接</button>
            <div class="footer">NAS Gallery</div>
            <script>function retry() { Android.retry(); }</script>
            </body>
            </html>
            """.trimIndent(),
            "text/html",
            "utf-8",
            null
        )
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

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        webView.restoreState(savedInstanceState)
    }

    override fun onDestroy() {
        connectivityManager.unregisterNetworkCallback(networkReceiver)
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}
