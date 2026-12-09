package com.precipite.spectra.wallets.tools

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.components.SpectraScaffold
import com.precipite.spectra.components.rememberNotice
import com.precipite.spectra.models.AppLocalization
import uniffi.spectra_core.Chain
import uniffi.spectra_core.WalletState
import uniffi.spectra_core.dappBrowserOpens
import uniffi.spectra_core.dappProviderScript

/**
 * The dapp browser: a WebView over the whole page, titled with the host it
 * shows, with Back, Forward and Reload under it and Done to close it. The
 * page's calls to the wallet's provider go to core through
 * [DappBrowserState]; an approval core asks for shows over the browser.
 * Closing it declines every request still waiting. The system back gesture
 * goes back a page while there is one, and closes the browser after. A
 * crashed or reclaimed renderer closes it too, as a WebView cannot outlive
 * its renderer.
 *
 * Turning Tor on closes it as well: a WebView makes its own connections,
 * outside Tor, so core lets no dapp browser open while Tor is on.
 *
 * The WebView goes with the page's composition: composed again after a
 * rotation, a theme or a language, the browser loads the page it showed.
 */
@Composable
internal fun DappBrowserView(wallet: WalletState, start: String) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var shown by rememberSaveable { mutableStateOf(start) }
    val browser = remember(wallet.id) { DappBrowserState(app, wallet, scope, shown) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    LaunchedEffect(browser.url) { shown = browser.url }
    LaunchedEffect(app.tor.status) { browser.torChanged() }
    LaunchedEffect(browser.isOver) { if (browser.isOver) navigator.dismiss(DappBrowserRoute(wallet.id, start)) }
    val current = browser.current
    // A signature's page covers the browser: nothing under it is read out.
    val isCovered = current?.coversBrowser == true

    BackHandler(enabled = browser.canGoBack) { webView?.goBack() }

    Box(Modifier.fillMaxSize()) {
        SpectraScaffold(
            title = browser.url.toUri().host ?: browser.url,
            modifier = if (isCovered) Modifier.clearAndSetSemantics {} else Modifier,
            onBack = null,
            actions = {
                TextButton(onClick = { navigator.pop() }) { Text(AppLocalization.string("Done")) }
            },
            bottomBar = {
                BottomAppBar(
                    actions = {
                        IconButton(onClick = { webView?.goBack() }, enabled = browser.canGoBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = AppLocalization.string("Back"))
                        }
                        IconButton(onClick = { webView?.goForward() }, enabled = browser.canGoForward) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = AppLocalization.string("Forward"))
                        }
                        IconButton(onClick = { webView?.reload() }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = AppLocalization.string("Reload"))
                        }
                    },
                )
            },
        ) { padding ->
            val notice = rememberNotice()
            LaunchedEffect(browser.failure) {
                browser.failure?.let { failure ->
                    notice(failure)
                    browser.failure = null
                }
            }
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                AndroidView(
                    factory = { context ->
                        dappWebView(context, browser, wallet.chainId).also {
                            webView = it
                            // Composed again with Tor turned on meanwhile, the browser
                            // loads nothing: it is closing.
                            if (dappBrowserOpens()) it.loadUrl(shown)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = {
                        it.importantForAccessibility = if (isCovered) {
                            View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        } else {
                            View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                        }
                    },
                    onRelease = {
                        browser.close()
                        webView = null
                        it.destroy()
                    },
                )
                if (browser.progress in 1..99) {
                    LinearProgressIndicator(progress = { browser.progress / 100f }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (current != null) key(current) { DappApprovalView(wallet, browser, current) }
    }
}

/** What the dapp WebView tells the browser holding it. */
internal interface DappWebViewHost {
    /** The main frame's history changed: [url] is the page now shown. */
    fun visited(url: String?, canGoBack: Boolean, canGoForward: Boolean)

    /** How much of the page has loaded, 0 to 100. */
    fun loaded(progress: Int)

    /** The page's main frame, at [origin] as the WebView reports it, posted [request]; [reply] answers it. */
    fun receive(origin: String, request: String, reply: (String) -> Unit)

    /** The renderer is gone, crashed or reclaimed: the WebView cannot be used again. */
    fun renderProcessGone()
}

/**
 * A WebView for dapps on [chain]: JavaScript and DOM storage on, no file or
 * content access, no mixed content and no JavaScript interface. Core's
 * provider for the network is injected at document start, and the page's
 * calls reach [host] through the `spectraDapp` web message listener, which
 * takes the main frame's alone: Android injects both into a page's frames
 * too, with no main-frame-only form, and the provider defines no wallet
 * there. Both go to every origin, as the origin rules have no form for every
 * https host; core refuses a page that is not https. The caller checks
 * [dappBrowserIsSupported] first.
 */
// A dapp provider is a JavaScript API; the page reaches the app only through the web message listener.
@SuppressLint("SetJavaScriptEnabled")
internal fun dappWebView(context: Context, host: DappWebViewHost, chain: Chain): WebView = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
    webViewClient = object : WebViewClient() {
        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            host.visited(url, view.canGoBack(), view.canGoForward())
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            host.renderProcessGone()
            return true
        }
    }
    webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            host.loaded(newProgress)
        }
    }
    val origins = setOf("*")
    if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
        WebViewCompat.addWebMessageListener(this, "spectraDapp", origins) { _, message, sourceOrigin, isMainFrame, replyProxy ->
            val request = if (message.type == WebMessageCompat.TYPE_STRING) message.data else null
            if (isMainFrame && request != null) {
                host.receive(sourceOrigin.toString(), request) { answer -> replyProxy.postMessage(answer) }
            }
        }
    }
    val provider = dappProviderScript(chain)
    if (provider != null && WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
        WebViewCompat.addDocumentStartJavaScript(this, provider, origins)
    }
}
