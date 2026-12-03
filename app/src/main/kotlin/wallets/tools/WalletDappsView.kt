package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.webkit.WebViewFeature
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Route
import com.precipite.spectra.app.runToCompletion
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.userErrorMessage
import com.precipite.spectra.wallets.title
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import uniffi.spectra_core.DappConnection
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletState
import uniffi.spectra_core.dappBrowserOpens
import java.net.URI
import java.net.URISyntaxException

/** The dapp browser on [url], for one wallet. */
internal data class DappBrowserRoute(val walletId: String, val url: String) : Route

/**
 * A Cardano wallet's dapps: an address to open in the dapp browser, and the
 * sites core holds as connected to the wallet, each opened again from its
 * row or disconnected. The page is composed again when the browser closes,
 * so the list is read again then. No site opens while Tor is on.
 */
@Composable
internal fun WalletDappsView(wallet: WalletState) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val connections = remember(wallet.id) { ToolRead<List<DappConnection>>() }
    suspend fun load() = connections.load { app.bridge.ready().dappConnections(wallet.id) }
    LaunchedEffect(wallet.id) { load() }
    var address by rememberSaveable { mutableStateOf("") }
    var refusal by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun open(url: String) {
        error = null
        when {
            !dappBrowserOpens() -> refusal = AppLocalization.string(
                "Dapps don't open while Tor is on, since a dapp could reveal your IP address outside Tor.",
            )
            !dappBrowserIsSupported() -> error = AppLocalization.string(
                "This device's WebView can't open a dapp. Update Android System WebView and try again.",
            )
            else -> navigator.push(DappBrowserRoute(wallet.id, url))
        }
    }

    fun openTyped() {
        val url = dappAddress(address)
        refusal = if (url == null) AppLocalization.string("Enter an https address.") else null
        url?.let(::open)
    }

    fun disconnect(origin: String) {
        scope.launch {
            error = null
            try {
                runToCompletion { app.bridge.ready().disconnectDapp(wallet.id, origin) }
                load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = userErrorMessage(failure)
            }
        }
    }

    SpectraPage(title = WalletAction.DAPPS.title, onRefresh = { load() }) {
        ToolSection(
            title = AppLocalization.string("Open a Dapp"),
            footer = AppLocalization.string(
                "A site you connect can read this wallet's addresses and balance. Spectra asks you before it signs anything.",
            ),
        ) {
            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    refusal = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("https://") },
                singleLine = true,
                isError = refusal != null,
                supportingText = refusal?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = { if (address.isNotBlank()) openTyped() }),
            )
            Button(onClick = ::openTyped, enabled = address.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text(AppLocalization.string("Open"))
            }
        }
        error?.let { WalletToolErrorSection(it) }
        ToolReadSections(connections) { connected ->
            ToolListSection(
                items = connected,
                title = AppLocalization.string("Connected Sites"),
                emptyText = AppLocalization.string("No connected sites."),
            ) { connection ->
                Row(
                    modifier = Modifier.clickable { open(connection.origin) }.spectraRowPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
                ) {
                    Text(
                        connection.origin,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.MiddleEllipsis,
                    )
                    ToolRowButton(
                        text = AppLocalization.string("Disconnect"),
                        onClick = { disconnect(connection.origin) },
                        destructive = true,
                    )
                }
            }
        }
    }
}

/**
 * The page a typed address opens: an https URL, `https://` put before a bare
 * host; `null` for any other scheme, or an address with no host.
 */
internal fun dappAddress(text: String): String? {
    val typed = text.trim()
    if (typed.isEmpty()) return null
    val url = if ("://" in typed) typed else "https://$typed"
    val uri = try {
        URI(url)
    } catch (_: URISyntaxException) {
        return null
    }
    return url.takeIf { uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrEmpty() }
}

/**
 * Whether this device's WebView can hold the dapp browser: it injects core's
 * provider at document start and takes the page's calls through a web
 * message listener, and refuses to open without either.
 */
internal fun dappBrowserIsSupported(): Boolean =
    WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER) &&
        WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
