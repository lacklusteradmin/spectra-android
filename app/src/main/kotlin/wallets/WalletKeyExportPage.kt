package com.precipite.spectra.wallets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.components.QRCodeImage
import com.precipite.spectra.components.SecureWindow
import com.precipite.spectra.components.SpectraDetailCard
import com.precipite.spectra.components.SpectraErrorText
import com.precipite.spectra.components.SpectraGap
import com.precipite.spectra.components.SpectraHintText
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraRowSection
import com.precipite.spectra.components.WalletPasswordField
import com.precipite.spectra.components.sensitiveData
import com.precipite.spectra.components.breakableAnywhere
import com.precipite.spectra.components.copySecretToClipboard
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraInsetFill
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.requiresPassword
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletKeyExport
import uniffi.spectra_core.WalletKeyKind

val WalletKeyKind.title: String
    get() = AppLocalization.string(
        when (this) {
            WalletKeyKind.PRIVATE_KEY -> "Private Key"
            WalletKeyKind.MONERO_SPEND_KEY -> "Spend Key"
            WalletKeyKind.MONERO_VIEW_KEY -> "View Key"
            WalletKeyKind.ACCOUNT_PUBLIC_KEY -> "Account Public Key"
            WalletKeyKind.ZCASH_VIEWING_KEY -> "Viewing Key"
        },
    )

val WalletKeyKind.subtitle: String
    get() = AppLocalization.string(
        when (this) {
            WalletKeyKind.PRIVATE_KEY -> "Signs for this wallet in any wallet that imports it."
            WalletKeyKind.MONERO_SPEND_KEY -> "With the view key and the address, restores this wallet."
            WalletKeyKind.MONERO_VIEW_KEY -> "With the address, shows this wallet's funds without spending them."
            WalletKeyKind.ACCOUNT_PUBLIC_KEY -> "Watches every address of this account without spending."
            WalletKeyKind.ZCASH_VIEWING_KEY ->
                "Shows this account's shielded and transparent funds, received and sent, without spending them."
        },
    )

/** Whether the key can sign: shown only after a warning, never as a QR. */
val WalletKeyKind.spends: Boolean get() = this == WalletKeyKind.PRIVATE_KEY || this == WalletKeyKind.MONERO_SPEND_KEY

/**
 * A wallet's keys, as other wallets import them. Core lists what this wallet
 * can export and writes each in its network's encoding; every export is shown
 * after device authentication, only on a page still on show
 * ([SecretRevealState]), and a copy stays on this device for a minute.
 */
@Composable
internal fun WalletKeyExportPage(walletId: String) {
    val app = LocalAppState.current
    val scope = rememberCoroutineScope()
    val wallet = app.wallet(walletId)
    // `null` until core has listed them, or while that read failed.
    var kinds by remember { mutableStateOf<List<WalletKeyKind>?>(null) }
    var listingError by remember { mutableStateOf<String?>(null) }
    var listingAttempt by remember { mutableIntStateOf(0) }
    // Never saved with the page: a password lives only while the page is shown.
    val password = remember { TextFieldState() }
    val reveal = remember { SecretRevealState<WalletKeyExport>() }
    val resumed = isLifecycleResumed()
    DisposableEffect(reveal) {
        reveal.activate(sceneIsActive = resumed)
        onDispose {
            password.clearText()
            reveal.deactivate()
        }
    }
    // The device prompt may pause the activity briefly. Leaving the app
    // invalidates the request as well as what it shows.
    SecretLifecycleEffect(
        onPause = { reveal.setSceneIsActive(false) },
        onResume = { reveal.setSceneIsActive(true) },
        onStop = {
            password.clearText()
            reveal.invalidate()
        },
    )
    LaunchedEffect(walletId, listingAttempt) {
        listingError = null
        try {
            kinds = app.bridge.ready().walletKeyExports(walletId)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            kinds = null
            listingError = userErrorMessage(failure)
        }
    }
    if (wallet == null) {
        LaunchedEffect(walletId) {
            reveal.invalidate()
            app.dismissWalletPages(walletId)
        }
        SpectraPage(title = WalletAction.EXPORT_KEYS.title) {}
        return
    }
    val needsPassword = wallet.signing.requiresPassword

    fun export(kind: WalletKeyKind) {
        val supplied = if (needsPassword) password.text.toString() else null
        scope.launch {
            val revealed = reveal.reveal(
                canPresent = { app.wallet(walletId) != null },
                operation = { app.exportWalletKey(wallet, kind, supplied) },
            )
            if (revealed == true) password.clearText()
        }
    }

    SpectraPage(title = WalletAction.EXPORT_KEYS.title) {
        listingError?.let { message ->
            SpectraDetailCard {
                SpectraErrorText(message)
                FilledTonalButton(onClick = { listingAttempt += 1 }) { Text(AppLocalization.string("Retry")) }
            }
        }
        SpectraRowSection(
            footer = AppLocalization.string(
                "Anyone with a private or spend key controls this wallet's funds; anyone with a view or account key sees all of its activity.",
            ),
        ) {
            kinds.orEmpty().forEach { kind ->
                row {
                    val enabled = !reveal.isRevealing && !(needsPassword && password.text.isEmpty())
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = enabled, role = Role.Button) { export(kind) }
                            .spectraRowPadding(),
                        verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs),
                    ) {
                        Text(
                            kind.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (enabled) MaterialTheme.colorScheme.onSurface else secondaryText,
                        )
                        Text(kind.subtitle, style = MaterialTheme.typography.bodySmall, color = secondaryText)
                    }
                }
            }
        }
        if (needsPassword) {
            SpectraDetailCard {
                WalletPasswordField(password, label = null, placeholder = AppLocalization.string("Wallet Password"))
            }
        }
        reveal.errorMessage?.let { SpectraDetailCard { SpectraErrorText(it) } }
    }

    val shown = reveal.revealed
    if (reveal.isShowingSecret && shown != null) {
        SecureWindow()
        KeyExportSheet(shown) {
            reveal.isShowingSecret = false
            reveal.clearSecret()
        }
    }
}

@Composable
private fun KeyExportSheet(export: WalletKeyExport, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var didCopy by remember(export) { mutableStateOf(false) }
    SecretSheet(title = export.kind.title, onDismiss = onDismiss) {
        SpectraDetailCard {
            Text(AppLocalization.string(export.format.note), style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            if (!export.kind.spends) {
                QRCodeImage(
                    export.value,
                    modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                )
            }
            Text(
                breakableAnywhere(export.value),
                modifier = Modifier
                    .sensitiveData()
                    .fillMaxWidth()
                    .spectraInsetFill()
                    .padding(SpectraLayout.Space.m),
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            )
            FilledTonalButton(onClick = {
                copySecretToClipboard(context, export.value)
                didCopy = true
            }) {
                Icon(
                    if (didCopy) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                SpectraGap()
                Text(
                    AppLocalization.string(if (didCopy) "Copied" else "Copy"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            SpectraHintText(AppLocalization.string("A copied key stays on this device and leaves the clipboard after a minute."))
        }
    }
}
