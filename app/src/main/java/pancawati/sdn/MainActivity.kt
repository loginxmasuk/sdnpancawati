package pancawati.sdn

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

class MainActivity : ComponentActivity() {

    private val prefsName = "prefs_sdn_pancawati"
    private val keyGasUrl = "gas_web_app_url"
    private val keyUsername = "username"

    private var activeWebView: WebView? = null

    companion object {
        private const val FALLBACK_WEB_APP_URL =
            "https://script.google.com/macros/s/AKfycbzBxo1K6q_gfWkAYhdsUmzn0271qOEMbtk80SrVHhYk5xLb-2hLhHkgdkdOmKK4TWNU/exec"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            WebAppScreen(
                initialUrl = resolveWebAppUrl(),
                onWebViewReady = { webView ->
                    activeWebView = webView
                    setupBackNavigation(webView)
                },
                onPageFinished = { webView ->
                    bindUsernameMapping(webView = webView)
                    injectActiveWebAppUrl(webView = webView)
                }
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Composable
    private fun WebAppScreen(
        initialUrl: String,
        onWebViewReady: (WebView) -> Unit,
        onPageFinished: (WebView) -> Unit
    ) {
        val context = LocalContext.current
        val webView = remember {
            WebView(context).apply {
                settings.apply {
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

                addJavascriptInterface(AndroidBridge(context, this), "AndroidBridge")
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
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

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.let(onPageFinished)
                    }
                }
                loadUrl(initialUrl)
                onWebViewReady(this)
            }
        }

        DisposableEffect(webView) {
            onDispose {
                activeWebView = null
                webView.destroy()
            }
        }

        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )
    }

    private fun setupBackNavigation(webView: WebView) {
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
            JSONObject(jsonText).optString("gas_web_app_url", "")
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

    private fun bindUsernameMapping(username: String? = null, webView: WebView? = activeWebView) {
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

        webView?.post {
            webView.evaluateJavascript(
                "if (typeof window.onNativeUsernameBound === 'function') { window.onNativeUsernameBound('$safeJs'); }",
                null
            )
        }
    }

    private fun injectActiveWebAppUrl(webView: WebView? = activeWebView) {
        val activeUrl = resolveWebAppUrl()
            .replace("\\", "\\\\")
            .replace("'", "\\'")

        webView?.post {
            webView.evaluateJavascript(
                "window.__ACTIVE_GAS_URL__ = '$activeUrl';",
                null
            )
        }
    }

    inner class AndroidBridge(
        private val context: Context,
        private val webView: WebView
    ) {
        @JavascriptInterface
        fun saveWebAppUrl(newUrl: String): Boolean {
            val trimmed = newUrl.trim()
            if (!isValidGasUrl(trimmed)) return false

            context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .edit()
                .putString(keyGasUrl, trimmed)
                .apply()

            runOnUiThread {
                injectActiveWebAppUrl(webView)
            }
            return true
        }

        @JavascriptInterface
        fun getWebAppUrl(): String = resolveWebAppUrl()

        @JavascriptInterface
        fun setUsername(username: String) {
            runOnUiThread {
                bindUsernameMapping(username = username, webView = webView)
            }
        }

        @JavascriptInterface
        fun getUsername(): String {
            return context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .getString(keyUsername, "") ?: ""
        }
    }
}
