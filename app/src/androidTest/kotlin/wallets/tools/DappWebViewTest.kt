package com.precipite.spectra.wallets.tools

import android.webkit.WebView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import uniffi.spectra_core.Chain
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * The dapp WebView gives a page core's provider for the wallet's network and
 * forwards the main frame's calls, with the origin the WebView reports; a
 * frame inside the page has no provider, and nothing it posts is forwarded.
 * A network that connects to no dapps gives the page no provider.
 */
@RunWith(AndroidJUnit4::class)
class DappWebViewTest {
    private class Call(val origin: String, val method: String)

    /** Answers every call `true`, as core answers `isEnabled`, and keeps what it was asked. */
    private class Host : DappWebViewHost {
        val calls = LinkedBlockingQueue<Call>()

        override fun visited(url: String?, canGoBack: Boolean, canGoForward: Boolean) = Unit

        override fun loaded(progress: Int) = Unit

        override fun renderProcessGone() = Unit

        override fun receive(origin: String, request: String, reply: (String) -> Unit) {
            val call = JSONObject(request)
            calls.add(Call(origin, call.getString("method")))
            reply(JSONObject().put("id", call.get("id")).put("result", true).toString())
        }
    }

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val host = Host()
    private lateinit var webView: WebView

    @Before
    fun supported() {
        assumeTrue(dappBrowserIsSupported())
    }

    /** [page] at https://dapp.test/, in the WebView a wallet on [chain] opens. */
    private fun load(chain: Chain, page: String) {
        instrumentation.runOnMainSync {
            webView = dappWebView(instrumentation.targetContext, host, chain)
            webView.loadDataWithBaseURL("https://dapp.test/", page, "text/html", "utf-8", null)
        }
    }

    /** Waits for the page's title to be [title], as JSON, and checks it is. */
    private fun awaitTitle(title: String) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (evaluate("document.title") != title && System.nanoTime() < deadline) Thread.sleep(100)
        assertEquals(title, evaluate("document.title"))
    }

    @After
    fun destroy() {
        if (::webView.isInitialized) instrumentation.runOnMainSync { webView.destroy() }
    }

    /** [script]'s value in the page, as JSON. */
    private fun evaluate(script: String): String {
        val latch = CountDownLatch(1)
        var value = ""
        instrumentation.runOnMainSync {
            webView.evaluateJavascript(script) {
                value = it
                latch.countDown()
            }
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS))
        return value
    }

    @Test
    fun theMainFramesCallReachesTheBrowserAndItsAnswerThePage() {
        load(Chain.CARDANO, CARDANO_PAGE)
        val call = host.calls.poll(20, TimeUnit.SECONDS)
        assertNotNull(call)
        assertEquals("https://dapp.test", call!!.origin)
        assertEquals("isEnabled", call.method)
        awaitTitle("\"true\"")
    }

    @Test
    fun aBitcoinWalletsPageCallsThroughBitcoinsProvider() {
        load(Chain.BITCOIN, BITCOIN_PAGE)
        val call = host.calls.poll(20, TimeUnit.SECONDS)
        assertNotNull(call)
        assertEquals("https://dapp.test", call!!.origin)
        assertEquals("getBalance", call.method)
        awaitTitle("\"true without cardano\"")
    }

    @Test
    fun aNetworkWithoutDappsGivesThePageNoProvider() {
        load(Chain.ETHEREUM, BARE_PAGE)
        awaitTitle("\"loaded\"")
        assertEquals("\"none\"", evaluate("(window.cardano || window.BitcoinProvider) ? 'some' : 'none'"))
    }

    @Test
    fun aFramesCallIsNotForwarded() {
        load(Chain.CARDANO, CARDANO_PAGE)
        // The frame has no provider, and posts to the listener itself as soon
        // as it loads.
        val frame = "document.querySelector('iframe').contentDocument.title"
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (evaluate(frame) != "\"posted without a provider\"" && System.nanoTime() < deadline) Thread.sleep(100)
        assertEquals("\"posted without a provider\"", evaluate(frame))
        Thread.sleep(1000)
        assertEquals(listOf("isEnabled"), generateSequence { host.calls.poll() }.map { it.method }.toList())
    }

    private companion object {
        val CARDANO_PAGE = """
            <!doctype html>
            <html><head><title>waiting</title></head><body>
            <iframe srcdoc="<script>
              const wallet = window.cardano &amp;&amp; window.cardano.spectra;
              window.spectraDapp.postMessage(JSON.stringify({ id: 1, method: 'enable', params: [] }));
              document.title = wallet ? 'posted with a provider' : 'posted without a provider';
            </script>"></iframe>
            <script>
              window.cardano.spectra.isEnabled().then((enabled) => { document.title = String(enabled); });
            </script>
            </body></html>
        """.trimIndent()

        val BITCOIN_PAGE = """
            <!doctype html>
            <html><head><title>waiting</title></head><body>
            <script>
              window.BitcoinProvider.request('getBalance').then((answer) => {
                document.title = String(answer.result) + (window.cardano ? ' with cardano' : ' without cardano');
              });
            </script>
            </body></html>
        """.trimIndent()

        val BARE_PAGE = """
            <!doctype html>
            <html><head><title>waiting</title></head><body>
            <script>document.title = 'loaded';</script>
            </body></html>
        """.trimIndent()
    }
}
