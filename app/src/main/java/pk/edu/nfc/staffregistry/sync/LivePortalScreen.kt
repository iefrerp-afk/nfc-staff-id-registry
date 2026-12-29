package pk.edu.nfc.staffregistry.sync

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LivePortalScreen(
    portalUrl: String = "https://nfciefrfsd.pythonanywhere.com/",
    homeUrl: String = "https://nfciefrfsd.pythonanywhere.com/",
    onOpenOfflineRegistry: (() -> Unit)? = null
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedTarget by remember { mutableStateOf(portalUrl) }
    var isLoading by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var isOfflineError by remember { mutableStateOf(false) }

    val portalHost = remember(homeUrl) { Uri.parse(homeUrl).host.orEmpty() }

    LaunchedEffect(portalUrl, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (portalUrl != lastLoadedTarget) {
            lastLoadedTarget = portalUrl
            isOfflineError = false
            isLoading = true
            wv.loadUrl(portalUrl)
        }
    }

    BackHandler(enabled = canGoBack) {
        webViewRef?.goBack()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim Portal Control Bar
        Surface(tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canGoBack) {
                        IconButton(onClick = { webViewRef?.goBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = "Live Attendance Portal",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = if (canGoBack) 0.dp else 8.dp)
                    )
                }
                Row {
                    IconButton(onClick = {
                        isOfflineError = false
                        lastLoadedTarget = homeUrl
                        webViewRef?.loadUrl(homeUrl)
                    }) {
                        Icon(Icons.Default.Home, contentDescription = "Portal Home")
                    }
                    IconButton(onClick = {
                        isOfflineError = false
                        webViewRef?.reload()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reload")
                    }
                }
            }
        }

        if (isLoading && !isOfflineError) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            builtInZoomControls = false
                            displayZoomControls = false
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                if (newProgress >= 100) isLoading = false
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val reqHost = request?.url?.host.orEmpty()
                                return reqHost != portalHost
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                isOfflineError = false
                                canGoBack = view?.canGoBack() == true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                canGoBack = view?.canGoBack() == true
                                CookieManager.getInstance().flush()
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    isLoading = false
                                    isOfflineError = true
                                }
                            }
                        }

                        setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                            try {
                                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                                val cookie = CookieManager.getInstance().getCookie(url)
                                val dmReq = DownloadManager.Request(Uri.parse(url)).apply {
                                    setMimeType(mimeType)
                                    if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                                    addRequestHeader("User-Agent", userAgent)
                                    setTitle(fileName)
                                    setDescription("Downloading NFC Attendance report...")
                                    setNotificationVisibility(
                                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                                    )
                                    setDestinationInExternalPublicDir(
                                        Environment.DIRECTORY_DOWNLOADS,
                                        fileName
                                    )
                                }
                                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                dm.enqueue(dmReq)
                                Toast.makeText(ctx, "Downloading $fileName...", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(ctx, "Download failed: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }

                        lastLoadedTarget = portalUrl
                        loadUrl(portalUrl)
                        webViewRef = this
                    }
                }
            )

            if (isOfflineError) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Portal Offline",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Unable to reach $portalHost. Check your internet connection or use your synced Offline Staff Registry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = {
                                isOfflineError = false
                                isLoading = true
                                webViewRef?.reload()
                            }) {
                                Text("Retry")
                            }
                            if (onOpenOfflineRegistry != null) {
                                OutlinedButton(onClick = onOpenOfflineRegistry) {
                                    Text("Open Offline Registry")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
