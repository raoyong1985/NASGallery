package com.nas.gallery
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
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
private val LOCAL_HOST = Uri.parse(URL_LOCAL).host ?: ""
private const val ERROR_HTML = """<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
<style>
&nbsp;&nbsp;* { margin: 0; padding: 0; box-sizing: border-box; }
&nbsp;&nbsp;body {
&nbsp;&nbsp;&nbsp;&nbsp;font-family: -apple-system, 'Helvetica Neue', 'PingFang SC', sans-serif;
&nbsp;&nbsp;&nbsp;&nbsp;background: #0F0F0F;
&nbsp;&nbsp;&nbsp;&nbsp;color: #E0E0E0;
&nbsp;&nbsp;&nbsp;&nbsp;display: flex;
&nbsp;&nbsp;&nbsp;&nbsp;flex-direction: column;
&nbsp;&nbsp;&nbsp;&nbsp;align-items: center;
&nbsp;&nbsp;&nbsp;&nbsp;justify-content: center;
&nbsp;&nbsp;&nbsp;&nbsp;min-height: 100vh;
&nbsp;&nbsp;&nbsp;&nbsp;padding: 24px;
&nbsp;&nbsp;&nbsp;&nbsp;text-align: center;
&nbsp;&nbsp;}
&nbsp;&nbsp;.icon { width: 80px; height: 80px; margin-bottom: 24px; opacity: 0.4; }
&nbsp;&nbsp;.icon svg { width: 100%; height: 100%; }
&nbsp;&nbsp;.title { font-size: 18px; font-weight: 600; color: #FFFFFF; margin-bottom: 8px; }
&nbsp;&nbsp;.subtitle { font-size: 14px; color: #888888; margin-bottom: 40px; line-height: 1.5; }
&nbsp;&nbsp;.btn {
&nbsp;&nbsp;&nbsp;&nbsp;display: inline-block; padding: 12px 48px; border: none; border-radius: 24px;
&nbsp;&nbsp;&nbsp;&nbsp;background: linear-gradient(135deg, #2d87f0, #1a6dd1); color: #FFFFFF;
&nbsp;&nbsp;&nbsp;&nbsp;font-size: 15px; font-weight: 500; cursor: pointer;
&nbsp;&nbsp;&nbsp;&nbsp;box-shadow: 0 4px 16px rgba(45, 135, 240, 0.3);
&nbsp;&nbsp;&nbsp;&nbsp;transition: transform 0.15s ease, box-shadow 0.15s ease;
&nbsp;&nbsp;}
&nbsp;&nbsp;.btn:active { transform: scale(0.96); box-shadow: 0 2px 8px rgba(45, 135, 240, 0.2); }
&nbsp;&nbsp;.footer { position: fixed; bottom: 24px; font-size: 12px; color: #444444; }
</style>
</head>
<body>
&nbsp;&nbsp;<div class="icon">
&nbsp;&nbsp;&nbsp;&nbsp;<svg viewBox="0 0 24 24" fill="none" stroke="#2d87f0" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<circle cx="12" cy="12" r="10"/>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<line x1="8" y1="12" x2="16" y2="12"/>
&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;<line x1="12" y1="8" x2="12" y2="16"/>
&nbsp;&nbsp;&nbsp;&nbsp;</svg>
&nbsp;&nbsp;</div>
&nbsp;&nbsp;<div class="title">无法连接到服务器</div>
&nbsp;&nbsp;<div class="subtitle">请检查网络连接或稍后重试</div>
&nbsp;&nbsp;<button class="btn" onclick="Android.retry()">重新连接</button>
&nbsp;&nbsp;<div class="footer">NAS Gallery</div>
&nbsp;&nbsp;<script>
&nbsp;&nbsp;&nbsp;&nbsp;function retry() { Android.retry(); }
&nbsp;&nbsp;</script>
</body>
</html>"""
class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private var isErrorShowing = false
    private var lastNetworkHost = ""
    // 网络变化监听
    private val networkReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val targetUrl = getBaseUrl()
            val targetHost = Uri.parse(targetUrl).host ?: return
            if (targetHost != lastNetworkHost) {
                lastNetworkHost = targetHost
                isErrorShowing = false
                webView.loadUrl(targetUrl)
            }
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
        // WebView 配置
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            allowFileAccess = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            // 启用 Cookie（NAS 登录可能需要）
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        }
        webView.isVerticalScrollBarEnabled = true
        webView.isHorizontalScrollBarEnabled = true
        // JS 接口：错误页重试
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
                if (!isErrorShowing) {
                    progressBar.visibility = View.VISIBLE
                }
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
            }
            @Suppress("DEPRECATION")
            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                showErrorPage()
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
                if (url.host == LOCAL_HOST) return false
                startActivity(Intent(Intent.ACTION_VIEW, url))
                return true
            }
        }
        lastNetworkHost = Uri.parse(getBaseUrl()).host ?: ""
        webView.loadUrl(getBaseUrl())
        // 右划返回
        var startX = 0f
        webView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { startX = event.x; false }
                MotionEvent.ACTION_UP -> {
                    if (event.x - startX > 100 && startX < 80 && !webView.canGoBack()) {
                        finish(); true
                    } else false
                }
                else -> false
            }
        }
        // 返回键
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isErrorShowing) {
                    if (isNetworkAvailable()) {
                        isErrorShowing = false
                        webView.loadUrl(getBaseUrl())
                    } else {
                        finish()
                    }
                } else if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
        // 注册网络变化监听
        val filter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
        registerReceiver(networkReceiver, filter)
    }
    private fun showErrorPage() {
        progressBar.visibility = View.GONE
        isErrorShowing = true
        webView.setBackgroundColor(0xFF0F0F0F.toInt())
        webView.loadDataWithBaseURL(null, ERROR_HTML, "text/html", "utf-8", null)
    }
    override fun onResume() {
        super.onResume()
        val targetUrl = getBaseUrl()
        val targetHost = Uri.parse(targetUrl).host ?: return
        if (targetHost != lastNetworkHost) {
            lastNetworkHost = targetHost
            isErrorShowing = false
            webView.loadUrl(targetUrl)
        }
    }
    private fun getBaseUrl(): String = if (isLanNetwork()) URL_LOCAL else URL_REMOTE
    private fun isLanNetwork(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
    private fun isNetworkAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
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
        unregisterReceiver(networkReceiver)
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}