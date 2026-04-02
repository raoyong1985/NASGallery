package com.nas.gallery

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.OnBackPressedCallback

private const val URL = "http://192.168.50.100"
private const val TIMEOUT = 10000L
private const val TAG = "NASGallery"

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var splashOverlay: FrameLayout
    private lateinit var errorOverlay: FrameLayout
    private lateinit var errorDetail: TextView
    private lateinit var btnRetry: Button
    private val handler = Handler(Looper.getMainLooper())

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        splashOverlay = findViewById(R.id.splashOverlay)
        errorOverlay = findViewById(R.id.errorOverlay)
        errorDetail = findViewById(R.id.errorDetail)
        btnRetry = findViewById(R.id.btnRetry)

        // 确保启动页可见，错误页隐藏
        errorOverlay.visibility = View.GONE
        splashOverlay.visibility = View.VISIBLE

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.cacheMode = WebSettings.LOAD_DEFAULT
        webView.settings.builtInZoomControls = true
        webView.settings.displayZoomControls = false
        webView.clearCache(true)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, req: WebResourceRequest?): Boolean {
                val url = req?.url ?: return false
                return if (url.host == Uri.parse(URL).host) false
                else { try { startActivity(Intent(Intent.ACTION_VIEW, url)) } catch (_: Exception) {}; true }
            }

            override fun onReceivedError(view: WebView?, req: WebResourceRequest?, error: WebResourceError?) {
                if (req?.isForMainFrame == true) showError(error?.description?.toString() ?: "无法连接")
            }

            override fun onReceivedHttpError(view: WebView?, req: WebResourceRequest?, resp: WebResourceResponse?) {
                if (req?.isForMainFrame == true && (resp?.statusCode ?: 0) >= 400) showError("HTTP ${resp?.statusCode}")
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, progress: Int) {
                progressBar.progress = progress
                progressBar.visibility = if (progress == 100) View.GONE else View.VISIBLE
            }
            override fun onReceivedTitle(view: WebView?, title: String?) {
                Log.i(TAG, "title: $title")
                if (title != null) hideSplash()
            }
        }

        btnRetry.setOnClickListener {
            webView.clearCache(true)
            errorOverlay.visibility = View.GONE
            splashOverlay.visibility = View.VISIBLE
            webView.loadUrl(URL)
        }

        // 10 秒超时
        handler.postDelayed({ if (splashOverlay.visibility == View.VISIBLE) showError("加载超时\n服务器: $URL") }, 10000L)

        webView.loadUrl(URL)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (webView.canGoBack()) webView.goBack() }
        })
    }

    private fun hideSplash() {
        handler.removeCallbacksAndMessages(null)
        // 最小 3 秒启动停留
        webView.postDelayed({ splashOverlay.visibility = View.GONE }, 3000L)
    }

    private fun showError(msg: String) {
        handler.removeCallbacksAndMessages(null)
        splashOverlay.clearAnimation()
        splashOverlay.visibility = View.GONE
        errorDetail.text = msg
        errorOverlay.visibility = View.VISIBLE
    }

    override fun onResume() { super.onResume(); webView.onResume() }
    override fun onPause() { webView.onPause(); super.onPause() }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        webView.destroy()
        super.onDestroy()
    }
}
