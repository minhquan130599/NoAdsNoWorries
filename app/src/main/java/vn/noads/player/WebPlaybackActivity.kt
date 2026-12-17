package vn.noads.player

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Explicit handoff to YouTube's mobile site. No extracted media URLs or JS bridges. */
class WebPlaybackActivity : ComponentActivity() {
    private var browser: WebView? = null
    private var custom by mutableStateOf<View?>(null)
    private var callback: WebChromeClient.CustomViewCallback? = null
    private var error by mutableStateOf("")
    private var busy by mutableStateOf(true)
    private lateinit var link: String

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        link =
            WebRoute.watch(intent.getStringExtra("id"), intent.getLongExtra("offset", 0))
                ?: run {
                    finish()
                    return
                }
        browser =
            runCatching { createBrowser() }
                .getOrElse {
                    error = "Thiết bị không có WebView khả dụng."
                    busy = false
                    null
                }
        val skin =
            GlassTheme.resolve(
                getSharedPreferences("local", MODE_PRIVATE).getString("glassTheme", null)
            )
        setContent {
            CompositionLocalProvider(LocalGlassTheme provides skin) {
                MaterialTheme(
                    colorScheme =
                        darkColorScheme(primary = skin.accent, background = skin.background)
                ) {
                    BackHandler { if (custom != null) leaveFull() else finish() }
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        Column(
                            Modifier.fillMaxSize().background(skin.background).safeDrawingPadding()
                        ) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Orb(Glyph.Down, "Quay lại", { finish() })
                                Text(
                                    "YouTube",
                                    Modifier.weight(1f).padding(start = 10.dp),
                                    color = Color.White,
                                )
                                TextButton(onClick = { external() }) { Text("Mở ngoài") }
                            }
                            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                            if (error.isNotEmpty()) {
                                Column(Modifier.padding(20.dp)) {
                                    Text(error, color = Color.White)
                                    if (browser != null)
                                        Button(
                                            onClick = {
                                                error = ""
                                                busy = true
                                                browser?.loadUrl(link)
                                            }
                                        ) {
                                            Text("Tải lại")
                                        }
                                }
                            }
                            browser?.let { web ->
                                AndroidView(
                                    factory = { web },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    update = {
                                        it.visibility =
                                            if (custom == null && error.isEmpty()) View.VISIBLE
                                            else View.INVISIBLE
                                    },
                                )
                            }
                        }
                        custom?.let { surface ->
                            AndroidView(factory = { surface }, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        browser?.loadUrl(link)
    }

    private fun external() {
        val target = browser?.url?.takeIf(WebRoute::allowed) ?: link
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
            .onFailure {
                Toast.makeText(this, "Không có ứng dụng mở liên kết.", Toast.LENGTH_SHORT).show()
            }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createBrowser() =
        WebView(this).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                mediaPlaybackRequiresUserGesture = true
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            webViewClient =
                object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        if (!request.isForMainFrame || WebRoute.allowed(request.url.toString()))
                            return false
                        Toast.makeText(
                                this@WebPlaybackActivity,
                                "Dùng Mở ngoài để tiếp tục trên trình duyệt.",
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                        return true
                    }

                    override fun onPageStarted(view: WebView, url: String, icon: Bitmap?) {
                        busy = true
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        busy = false
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        problem: WebResourceError,
                    ) {
                        if (request.isForMainFrame) {
                            busy = false
                            error = "Không thể mở YouTube. Kiểm tra mạng và thử lại."
                        }
                    }

                    override fun onReceivedHttpError(
                        view: WebView,
                        request: WebResourceRequest,
                        response: WebResourceResponse,
                    ) {
                        if (request.isForMainFrame) {
                            busy = false
                            error = "YouTube trả về HTTP ${response.statusCode}."
                        }
                    }
                }
            webChromeClient =
                object : WebChromeClient() {
                    override fun onShowCustomView(view: View, cb: CustomViewCallback) {
                        if (custom != null) {
                            cb.onCustomViewHidden()
                            return
                        }
                        custom = view
                        callback = cb
                        WindowInsetsControllerCompat(window, window.decorView)
                            .hide(WindowInsetsCompat.Type.systemBars())
                    }

                    override fun onHideCustomView() {
                        leaveFull()
                    }
                }
        }

    private fun leaveFull() {
        val last = callback
        callback = null
        custom = null
        WindowInsetsControllerCompat(window, window.decorView)
            .show(WindowInsetsCompat.Type.systemBars())
        last?.onCustomViewHidden()
    }

    override fun onPause() {
        browser?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        browser?.onResume()
    }

    override fun onDestroy() {
        if (custom != null) leaveFull()
        browser?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.stopLoading()
            it.webChromeClient = null
            it.destroy()
        }
        browser = null
        super.onDestroy()
    }
}
