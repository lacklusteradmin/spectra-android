package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.precipite.spectra.app.AppState
import com.precipite.spectra.app.DeviceAuthenticationAction
import com.precipite.spectra.app.authenticate
import com.precipite.spectra.app.runToCompletion
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.requiresPassword
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import uniffi.spectra_core.DappApproval
import uniffi.spectra_core.DappReply
import uniffi.spectra_core.WalletState
import uniffi.spectra_core.dappBrowserOpens
import uniffi.spectra_core.declineDappRequest

/**
 * A call the page made that waits for the user: core's review of it, the
 * origin and request core takes back with the answer, and where the answer
 * goes.
 */
internal class PendingDappRequest(
    val origin: String,
    val request: String,
    val approval: DappApproval,
    val reply: (String) -> Unit,
) {
    var isWorking by mutableStateOf(false)
        internal set

    /** Why the last approval failed: the device check, or core's refusal. */
    var error by mutableStateOf<String?>(null)
        internal set

    /** Core refused the approval: the request can only be declined. */
    var isRefused by mutableStateOf(false)
        internal set
}

/**
 * The dapp browser's side of the provider core gives one wallet's pages.
 * Each call the page's main frame posts goes to core with the origin the
 * WebView reports for that frame, and core's answer goes back to the page
 * unread. What core asks the user to approve waits here, shown one at a time
 * in the order core asked; the rest wait behind it.
 */
internal class DappBrowserState(
    private val app: AppState,
    private val wallet: WalletState,
    private val scope: CoroutineScope,
    start: String,
) : DappWebViewHost {
    /** The page shown, as the WebView last reported it. */
    var url by mutableStateOf(start)
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set

    /** How much of the page has loaded, 0 to 100. */
    var progress by mutableIntStateOf(0)
        private set

    /** A call that could not reach core, said once in the browser's snackbar. */
    var failure by mutableStateOf<String?>(null)

    /**
     * The browser cannot go on, and closes: its WebView's renderer is gone,
     * or Tor is on.
     */
    var isOver by mutableStateOf(false)
        private set

    private val pending = mutableStateListOf<PendingDappRequest>()
    private var isClosed = false

    /** The request shown to the user; the others wait behind it. */
    val current: PendingDappRequest? get() = pending.firstOrNull()

    override fun visited(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
        url?.let { this.url = it }
        this.canGoBack = canGoBack
        this.canGoForward = canGoForward
    }

    override fun loaded(progress: Int) {
        this.progress = progress
    }

    /**
     * The page's call [request], from the main frame of [origin]: answered
     * at once when core answers it, a refusal included, and queued when core
     * asks the user first. A call that cannot reach core, as when the wallet
     * store does not open, is not answered: the page's promise stays
     * pending, and the browser says why.
     */
    override fun receive(origin: String, request: String, reply: (String) -> Unit) {
        scope.launch {
            try {
                when (val answer = app.bridge.ready().dappRequest(wallet.id, origin, request)) {
                    is DappReply.Answer -> answer(reply, answer.json)
                    is DappReply.Approval -> pending.add(PendingDappRequest(origin, request, answer.approval, reply))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failure = userErrorMessage(error)
            }
        }
    }

    /** Whether approving [request] takes the wallet's password. */
    fun needsPassword(request: PendingDappRequest): Boolean = request.approval.signs && wallet.signing.requiresPassword

    /**
     * Approve [request]: the device owner proves themselves first when it
     * signs, then core reviews it again and answers, with [password] where
     * the wallet's signing takes it; the field is cleared once core has it.
     * A refusal from core stays on the request, which can then only be
     * declined. A request declined meanwhile is not answered again.
     */
    fun approve(request: PendingDappRequest, password: TextFieldState?) {
        scope.launch {
            request.isWorking = true
            request.error = null
            try {
                if (request.approval.signs) {
                    val failure = app.authenticate(
                        DeviceAuthenticationAction.SEND,
                        AppLocalization.format("Authenticate to sign from %@", wallet.name),
                    )
                    if (failure != null) {
                        request.error = failure
                        return@launch
                    }
                }
                val secret = password?.text?.toString()?.takeIf { needsPassword(request) }
                val json = try {
                    runToCompletion {
                        app.bridge.ready().approveDappRequest(
                            wallet.id,
                            request.origin,
                            request.request,
                            request.approval.digest,
                            secret,
                        )
                    }
                } finally {
                    password?.clearText()
                }
                if (pending.remove(request)) answer(request.reply, json)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                request.error = userErrorMessage(error)
                request.isRefused = true
            } finally {
                request.isWorking = false
            }
        }
    }

    /** Decline [request]: core words the page's answer. */
    fun decline(request: PendingDappRequest) {
        if (pending.remove(request)) answer(request.reply, declineDappRequest(request.request))
    }

    /** The browser is closing: every request still waiting is declined, and nothing is answered after. */
    fun close() {
        pending.toList().forEach(::decline)
        isClosed = true
    }

    /**
     * Tor's status changed: when core no longer lets a dapp browser open, as
     * when Tor is turned on, every request still waiting is declined and the
     * browser closes.
     */
    fun torChanged() {
        if (dappBrowserOpens()) return
        close()
        isOver = true
    }

    /** The renderer the page ran in is gone: nothing can be answered, and the browser closes. */
    override fun renderProcessGone() {
        isClosed = true
        isOver = true
    }

    private fun answer(reply: (String) -> Unit, json: String) {
        if (!isClosed) reply(json)
    }
}
