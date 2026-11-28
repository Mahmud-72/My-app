package com.example.ui.apps

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.BrowserBookmark
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.IceWhite

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DeskBrowserWindow(
    initialUrl: String,
    isDesktopMode: Boolean,
    bookmarks: List<BrowserBookmark>,
    onUrlSubmitted: (String) -> Unit,
    onToggleDesktopMode: () -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onLaunchExternalChrome: () -> Unit
) {
    var addressInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var pageTitle by remember { mutableStateOf("DeskBrowser") }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Browser Toolbar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E1420))
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = { webViewRef?.goBack() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = IceWhite, modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = { webViewRef?.goForward() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", tint = IceWhite, modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = IceWhite, modifier = Modifier.size(17.dp))
            }

            // Address Bar
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp)
            ) {
                BasicTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = IceWhite),
                    cursorBrush = SolidColor(CyanAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            onUrlSubmitted(addressInput)
                            val target = normalizeBrowserUrl(addressInput)
                            addressInput = target
                            webViewRef?.loadUrl(target)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("browser_url_input")
                )
            }

            // PC Desktop View Toggle
            IconButton(
                onClick = {
                    onToggleDesktopMode()
                    webViewRef?.let { wv ->
                        val nextDesktop = !isDesktopMode
                        wv.settings.userAgentString = if (nextDesktop) DESKTOP_USER_AGENT else null
                        wv.settings.useWideViewPort = nextDesktop
                        wv.settings.loadWithOverviewMode = nextDesktop
                        wv.reload()
                    }
                },
                modifier = Modifier.size(34.dp).testTag("browser_desktop_ua_toggle")
            ) {
                Icon(
                    Icons.Rounded.Computer,
                    contentDescription = "PC Desktop Mode",
                    tint = if (isDesktopMode) CyanAccent else CoolGray,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = { onAddBookmark(pageTitle, addressInput) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark", tint = CoolGray, modifier = Modifier.size(17.dp))
            }

            IconButton(
                onClick = onLaunchExternalChrome,
                modifier = Modifier.size(34.dp).testTag("browser_open_chrome_button")
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open Chrome", tint = CyanAccent, modifier = Modifier.size(18.dp))
            }
        }

        // Bookmarks Bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B101A))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            bookmarks.forEach { bm ->
                Text(
                    text = bm.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGray,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .clickable {
                            addressInput = bm.url
                            onUrlSubmitted(bm.url)
                            webViewRef?.loadUrl(bm.url)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = CyanAccent,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        // Real WebView
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.setSupportZoom(true)
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.useWideViewPort = isDesktopMode
                    settings.loadWithOverviewMode = isDesktopMode
                    if (isDesktopMode) {
                        settings.userAgentString = DESKTOP_USER_AGENT
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            if (!url.isNullOrBlank()) addressInput = url
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) addressInput = url
                            pageTitle = view?.title ?: "DeskBrowser"
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(normalizeBrowserUrl(initialUrl))
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

private fun normalizeBrowserUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> "https://www.google.com/search?q=${trimmed.replace(" ", "+")}"
    }
}
