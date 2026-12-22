package pancawati.sdn

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    private val prefsName = "prefs_sdn_pancawati"
    private val keyGasUrl = "gas_web_app_url"
    private val keyUsername = "username"

    companion object {
        private const val FALLBACK_WEB_APP_URL =
            "https://script.google.com/macros/s/AKfycbzBxo1K6q_gfWkAYhdsUmzn0271qOEMbtk80SrVHhYk5xLb-2hLhHkgdkdOmKK4TWNU/exec"
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        configureWebView()
        setupBackNavigation()

        webView.loadUrl(resolveWebAppUrl())
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }

        webView.addJavascriptInterface(AndroidBridge(this), "AndroidBridge")
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                return if (url.startsWith("http://") || url.startsWith("https://")) {
                    false
                } else {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: Exception) {
                    }
                    true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                bindUsernameMapping()
                injectActiveWebAppUrl()
            }
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun resolveWebAppUrl(): String {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val savedUrl = prefs.getString(keyGasUrl, null)?.trim()
        if (!savedUrl.isNullOrEmpty() && isValidGasUrl(savedUrl)) {
            return savedUrl
        }

        val assetUrl = readUrlFromAssetsConfig()?.trim()
        if (!assetUrl.isNullOrEmpty() && isValidGasUrl(assetUrl)) {
            return assetUrl
        }

        return FALLBACK_WEB_APP_URL
    }

    private fun readUrlFromAssetsConfig(): String? {
        return try {
            val jsonText: String = assets.open("app_config.json")
                .bufferedReader()
                .use { reader -> reader.readText() }
            val json: JSONObject = JSONObject(jsonText)
            json.optString("gas_web_app_url", "")
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidGasUrl(url: String): Boolean {
        return try {
            val uri = Uri.parse(url)
            uri.scheme == "https" && (uri.host?.endsWith("script.google.com") == true)
        } catch (_: Exception) {
            false
        }
    }

    private fun bindUsernameMapping(username: String? = null) {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val resolvedUsername = (username
            ?: intent?.getStringExtra(keyUsername)
            ?: prefs.getString(keyUsername, "")
            ?: "").trim()

        if (resolvedUsername.isNotEmpty()) {
            prefs.edit().putString(keyUsername, resolvedUsername).apply()
        }

        val safeJs = resolvedUsername
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", "")
            .replace("\r", "")

        webView.post {
            webView.evaluateJavascript(
                "if (typeof window.onNativeUsernameBound === 'function') { window.onNativeUsernameBound('$safeJs'); }",
                null
            )
        }
    }

    private fun injectActiveWebAppUrl() {
        val activeUrl = resolveWebAppUrl()
            .replace("\\", "\\\\")
            .replace("'", "\\'")

        webView.post {
            webView.evaluateJavascript(
                "window.__ACTIVE_GAS_URL__ = '$activeUrl';",
                null
            )
        }
    }

    inner class AndroidBridge(private val context: Context) {

        @JavascriptInterface
        fun saveWebAppUrl(newUrl: String): Boolean {
            val trimmed = newUrl.trim()
            if (!isValidGasUrl(trimmed)) return false

            context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .edit()
                .putString(keyGasUrl, trimmed)
                .apply()

            runOnUiThread {
                injectActiveWebAppUrl()
            }
            return true
        }

        @JavascriptInterface
        fun getWebAppUrl(): String = resolveWebAppUrl()

        @JavascriptInterface
        fun setUsername(username: String) {
            runOnUiThread {
                bindUsernameMapping(username)
            }
        }

        @JavascriptInterface
        fun getUsername(): String {
            return context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .getString(keyUsername, "") ?: ""
        }
    }
}
