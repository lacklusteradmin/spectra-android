package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.DeviceAuthenticationAction
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Route
import com.precipite.spectra.app.authenticate
import com.precipite.spectra.app.refreshBalances
import com.precipite.spectra.app.runToCompletion
import com.precipite.spectra.components.AddressEntryRow
import com.precipite.spectra.components.CopyButton
import com.precipite.spectra.components.QRCodeImage
import com.precipite.spectra.components.SpectraHintText
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.WalletPasswordField
import com.precipite.spectra.components.readableAddress
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.coinSymbol
import com.precipite.spectra.models.isWatchOnly
import com.precipite.spectra.models.requiresPassword
import com.precipite.spectra.models.userErrorMessage
import com.precipite.spectra.send.FurtherRecipientRows
import com.precipite.spectra.wallets.PrivateFundsFlow
import com.precipite.spectra.wallets.ScanRun
import com.precipite.spectra.wallets.title
import kotlinx.coroutines.CancellationException
import uniffi.spectra_core.Chain
import uniffi.spectra_core.SendArtifact
import uniffi.spectra_core.SendPayment
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletOperation
import uniffi.spectra_core.WalletState
import uniffi.spectra_core.ZcashShieldedStatus
import java.util.UUID
import uniffi.spectra_core.displayAddress
import uniffi.spectra_core.readScannedPayment

/** Shielding transparent funds, or paying from the shielded pool. */
internal data class ShieldedTransactionRoute(val walletId: String, val flow: PrivateFundsFlow) : Route

/**
 * A Zcash wallet's shielded funds, as core keeps them: the scan from the
 * wallet's restore height through a lightwalletd server, the unified address
 * it receives at, moving its transparent funds into the shielded pool, and
 * paying from it, which a wallet watched by its viewing key cannot. Core
 * builds each transaction; its page signs and
 * broadcasts it through the same stages as any send.
 */
@Composable
internal fun WalletShieldedFundsView(wallet: WalletState) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    var status by remember { mutableStateOf<ZcashShieldedStatus?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scan = remember(wallet.id) { ScanRun() }
    // A wallet watched by its viewing key scans and shows its funds and
    // spends none of them.
    val canSpend = !wallet.signing.isWatchOnly

    suspend fun load() {
        try {
            status = app.bridge.ready().zcashShieldedStatus(wallet.id)
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = userErrorMessage(failure)
        }
    }

    /**
     * Scan one core batch at a time until the scan is complete. Core keeps
     * every batch, so a cancelled scan resumes where it stopped; the first
     * batch makes the shielded account from the seed, and only it asks for
     * the password.
     */
    suspend fun run(request: UUID) {
        try {
            scan.error = null
            val makesAccount = status?.ready != true
            if (makesAccount) {
                val failure = app.authenticate(DeviceAuthenticationAction.SEND, AppLocalization.string("Authorize the shielded scan"))
                if (failure != null) {
                    scan.error = failure
                    return
                }
            }
            val password = if (makesAccount && scan.password.text.isNotEmpty()) scan.password.text.toString() else null
            try {
                while (scan.isCurrent(request)) {
                    val next = runToCompletion { app.bridge.ready().syncZcashShielded(wallet.id, password) }
                    if (!scan.isCurrent(request)) return
                    status = next
                    if (next.complete) break
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (scan.isCurrent(request)) scan.error = userErrorMessage(failure)
                return
            }
            app.refreshBalances()
        } finally {
            scan.finish(request)
        }
    }

    LaunchedEffect(wallet.id) { load() }
    LaunchedEffect(scan.requestId) { scan.requestId?.let { run(it) } }
    DisposableEffect(scan) { onDispose { scan.cancel() } }

    SpectraPage(title = WalletAction.SHIELDED_FUNDS.title) {
        val current = status
        val failure = error
        when {
            current != null -> {
                ShieldedScanSection(wallet, current, scan)
                if (current.ready) {
                    PrivateBalanceSection(
                        wallet = wallet,
                        spendable = current.spendable,
                        pending = current.pending,
                        complete = current.complete,
                    ) {
                        if (current.shieldable != "0") {
                            SpectraValueRow(
                                label = AppLocalization.string("Transparent, to Shield"),
                                value = AmountPresentation.exactAmount(current.shieldable, wallet.chainId.coinSymbol),
                                isHidden = app.preferences.hideBalances,
                            )
                            if (canSpend) {
                                FilledTonalButton(
                                    onClick = { navigator.push(ShieldedTransactionRoute(wallet.id, PrivateFundsFlow.MOVE_IN)) },
                                    enabled = !scan.isRunning,
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(AppLocalization.string("Shield Transparent Funds")) }
                            }
                        }
                        if (canSpend) {
                            FilledTonalButton(
                                onClick = { navigator.push(ShieldedTransactionRoute(wallet.id, PrivateFundsFlow.SEND)) },
                                enabled = !scan.isRunning && current.spendable != "0",
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(AppLocalization.string("Send Shielded Funds")) }
                        }
                    }
                }
                current.address?.let { address ->
                    PrivateAddressSection(
                        chain = wallet.chainId,
                        address = address,
                        title = AppLocalization.string("Shielded Address"),
                        footer = AppLocalization.string(
                            "A unified address with Orchard and Sapling receivers. Funds sent here are shielded; the wallet's transparent address stays unlinked to it.",
                        ),
                    )
                }
            }
            failure != null -> WalletToolErrorSection(failure)
            else -> WalletToolLoadingSection()
        }
    }
}

@Composable
private fun ShieldedScanSection(wallet: WalletState, status: ZcashShieldedStatus, scan: ScanRun) {
    ToolSection(
        footer = AppLocalization.string(
            "This device reads every block from the restore height on and finds what was sent to this wallet; the keys never leave it. The server sees which transactions are fetched in full, and the transparent address.",
        ),
    ) {
        SpectraValueRow(label = AppLocalization.string("Restore Height"), value = status.restoreHeight.toString())
        if (status.ready) {
            SpectraValueRow(
                label = AppLocalization.string("Scanned"),
                value = "${status.scannedHeight} / ${status.chainTipHeight}",
            )
        }
        if (scan.isRunning) {
            LinearProgressIndicator(
                progress = { status.progressPermille.toFloat() / 1000f },
                modifier = Modifier.fillMaxWidth(),
            )
            if (status.unreadTransactions > 0u) {
                SpectraHintText(
                    AppLocalization.format("Reading %@ transactions found by the scan.", status.unreadTransactions.toString()),
                )
            }
            FilledTonalButton(onClick = { scan.cancel() }) { Text(AppLocalization.string("Cancel")) }
        } else {
            // The first batch makes the shielded account from the seed, or a
            // watched wallet's from its viewing key.
            val asksPassword = !status.ready && wallet.signing.requiresPassword
            if (asksPassword) WalletPasswordField(scan.password)
            Button(
                onClick = { scan.begin() },
                enabled = !(asksPassword && scan.password.text.isEmpty()),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(AppLocalization.string(if (status.complete) "Scan Again" else "Scan for Shielded Funds"))
            }
        }
        scan.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

/** The address a private-funds page receives at: its code, its text and its copy button. */
@Composable
internal fun PrivateAddressSection(chain: Chain, address: String, title: String, footer: String) {
    ToolSection(title = title, footer = footer) {
        QRCodeImage(text = address, modifier = Modifier.widthIn(max = 220.dp).align(Alignment.CenterHorizontally))
        SelectionContainer {
            Text(readableAddress(address, chain), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
        }
        CopyButton(value = address, title = AppLocalization.string("Copy Address"), wide = true)
    }
}

/** One recipient of a shielded payment, as typed or scanned. */
private data class ShieldedPaymentDraft(val address: String = "", val amount: String = "", val memo: String = "") {
    val isBlank: Boolean get() = address.isBlank() && amount.isBlank() && memo.isBlank()
}

private val ShieldedPaymentsSaver = listSaver<List<ShieldedPaymentDraft>, String>(
    save = { drafts -> drafts.flatMap { listOf(it.address, it.amount, it.memo) } },
    restore = { saved -> saved.chunked(3) { ShieldedPaymentDraft(it[0], it[1], it[2]) } },
)

/**
 * Shielding, or a payment's recipients, each with its amount and memo; then
 * the transaction core builds, signed and broadcast through the stages to
 * the network's lightwalletd servers.
 */
@Composable
internal fun ShieldedTransactionView(wallet: WalletState, flow: PrivateFundsFlow) {
    val app = LocalAppState.current
    var payments by rememberSaveable(stateSaver = ShieldedPaymentsSaver) { mutableStateOf(listOf(ShieldedPaymentDraft())) }
    // Shielding asks for nothing and is built as the page opens. A recipient
    // row left blank is dropped; the first is required.
    val formIsComplete = if (flow == PrivateFundsFlow.SEND) {
        payments.first().address.isNotBlank() && payments.first().amount.isNotBlank()
    } else {
        null
    }

    fun edit(index: Int, change: (ShieldedPaymentDraft) -> ShieldedPaymentDraft) {
        payments = payments.mapIndexed { at, payment -> if (at == index) change(payment) else payment }
    }

    // A scanned ZIP-321 code fills its row and adds the payments it asks for
    // after it, replacing the ones typed.
    fun readScan(index: Int, payload: String): String {
        val scanned = readScannedPayment(wallet.chainId, null, payload)
        val head = payments.take(index + 1).toMutableList()
        head[index] = head[index].copy(
            amount = scanned.amount?.let { AmountPresentation.decimalFieldText(it) } ?: head[index].amount,
            memo = scanned.memo?.value ?: head[index].memo,
        )
        payments = if (scanned.furtherPayments.isEmpty()) {
            head + payments.drop(index + 1)
        } else {
            head + scanned.furtherPayments.map {
                ShieldedPaymentDraft(it.address, AmountPresentation.decimalFieldText(it.amount), it.memo.orEmpty())
            }
        }
        return scanned.address
    }

    suspend fun build(): SendArtifact = when (flow) {
        PrivateFundsFlow.MOVE_IN -> app.bridge.ready().buildZcashShielding(wallet.id)
        PrivateFundsFlow.SEND -> app.bridge.ready().buildZcashShieldedSend(
            wallet.id,
            payments.filterIndexed { index, payment -> index == 0 || !payment.isBlank }.map {
                SendPayment(
                    address = it.address.trim(),
                    amount = AmountPresentation.canonicalDecimalInput(it.amount),
                    memo = it.memo.trim().ifEmpty { null },
                )
            },
        )
    }

    WalletOperationPage(
        wallet = wallet,
        title = AppLocalization.string(if (flow == PrivateFundsFlow.MOVE_IN) "Shield Transparent Funds" else "Send Shielded Funds"),
        authenticationReason = AppLocalization.format("Authenticate to send shielded funds from %@", wallet.name),
        submittedText = AppLocalization.string("Submitted. The funds move once it confirms; scan again to see them."),
        formIsComplete = formIsComplete,
        endpoints = { app.bridge.ready().zcashShieldedBroadcastEndpoints(it) },
        build = { build() },
        fields = {
            payments.forEachIndexed { index, payment ->
                ToolSection(
                    title = if (index == 0) null else AppLocalization.string("Further Recipients"),
                    footer = if (index == payments.lastIndex) {
                        AppLocalization.string(
                            "A unified or Sapling address receives privately; a transparent one is public. A memo reaches only a shielded recipient, and only the recipient reads it. A TEX address is paid through a one-time transparent address of this wallet.",
                        )
                    } else {
                        null
                    },
                ) {
                    AddressEntryRow(
                        title = AppLocalization.string("Destination Address"),
                        text = payment.address,
                        onTextChange = { address -> edit(index) { it.copy(address = address) } },
                        chain = wallet.chainId,
                        contacts = app.addressBook.entries.filter { it.chainId == wallet.chainId },
                        readScan = { readScan(index, it) },
                    )
                    AmountField(value = payment.amount, onValueChange = { amount -> edit(index) { it.copy(amount = amount) } })
                    OutlinedTextField(
                        value = payment.memo,
                        onValueChange = { memo -> edit(index) { it.copy(memo = memo) } },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(AppLocalization.string("Memo (Optional)")) },
                        maxLines = 4,
                    )
                    if (index > 0) {
                        TextButton(
                            onClick = { payments = payments.filterIndexed { at, _ -> at != index } },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text(AppLocalization.string("Remove Recipient")) }
                    }
                }
            }
            FilledTonalButton(
                onClick = { payments = payments + ShieldedPaymentDraft() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(AppLocalization.string("Add Recipient")) }
        },
    ) { artifact ->
        when (val operation = artifact?.operation) {
            is WalletOperation.ShieldTransparent -> ToolSection(
                footer = AppLocalization.string(
                    "Every transparent output of this wallet moves into its own shielded pool. The transaction shows the transparent address it came from.",
                ),
            ) {
                SpectraValueRow(
                    label = AppLocalization.string("Shielded"),
                    value = app.amounts.formattedNativeAmount(operation.amount, wallet.chainId),
                )
            }
            is WalletOperation.ShieldedPayment -> PrivatePaymentSummary(wallet, artifact, memo = operation.memo)
            else -> Unit
        }
    }
}

/**
 * A payment out of a wallet's private funds, as both private-funds pages
 * review it: the recipient, the amount, and the memo it carries.
 */
@Composable
internal fun PrivatePaymentSummary(wallet: WalletState, artifact: SendArtifact, memo: String?) {
    val app = LocalAppState.current
    ToolSection {
        IdentifierValueRow(AppLocalization.string("To"), displayAddress(artifact.chainId, artifact.recipient))
        SpectraValueRow(
            label = AppLocalization.string("Amount"),
            value = app.amounts.formattedNativeAmount(artifact.amount, wallet.chainId),
        )
        memo?.let { SpectraValueRow(label = AppLocalization.string("Memo"), value = it) }
        FurtherRecipientRows(artifact.chainId, artifact.symbol, artifact.additionalPayments)
    }
}
