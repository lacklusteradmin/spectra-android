package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.DeviceAuthenticationAction
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.authenticate
import com.precipite.spectra.components.CopyButton
import com.precipite.spectra.components.SpectraColors
import com.precipite.spectra.components.SpectraLabel
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.WalletPasswordField
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.isWatchOnly
import com.precipite.spectra.models.requiresPassword
import com.precipite.spectra.models.userErrorMessage
import com.precipite.spectra.wallets.title
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import uniffi.spectra_core.MoneroPaymentCheck
import uniffi.spectra_core.MoneroReserve
import uniffi.spectra_core.MoneroReserveCheck
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletState

private enum class ProofKind(val key: String) {
    PAYMENT("Payment Proof"),
    SPEND("Spend Proof"),
    RESERVE("Reserve Proof"),
}

private enum class ProofMode(val key: String) { MAKE("Make"), CHECK("Check") }

private sealed interface ProofOutcome {
    val holds: Boolean

    data class Payment(val check: MoneroPaymentCheck) : ProofOutcome {
        override val holds get() = check.good
    }

    data class Spend(override val holds: Boolean) : ProofOutcome

    data class Reserve(val check: MoneroReserveCheck) : ProofOutcome {
        override val holds get() = check.good
    }
}

/**
 * Monero's proofs, as monero-wallet-cli makes and checks them: that a
 * transaction paid an address, that this wallet sent a transaction, and what
 * the wallet holds. Core makes each with the wallet's keys and checks each
 * against the network's daemon; this page forwards what is typed and shows
 * what core answers.
 */
@Composable
internal fun MoneroProofsView(wallet: WalletState) {
    val app = LocalAppState.current
    val scope = rememberCoroutineScope()
    var kind by rememberSaveable { mutableStateOf(ProofKind.PAYMENT) }
    var mode by rememberSaveable { mutableStateOf(ProofMode.MAKE) }
    var txid by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var proofInput by rememberSaveable { mutableStateOf("") }
    var wholeWallet by rememberSaveable { mutableStateOf(true) }
    var accountInput by rememberSaveable { mutableStateOf("0") }
    var amount by rememberSaveable { mutableStateOf("") }
    // Typed for one proof; never saved with the page.
    val password = remember { TextFieldState() }
    var made by remember { mutableStateOf<String?>(null) }
    var outcome by remember { mutableStateOf<ProofOutcome?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    // Counts the edits to what is asked, so an answer to an earlier question
    // is never shown beside a later one.
    var question by remember { mutableIntStateOf(0) }

    val chain = wallet.chainId
    val needsPassword = wallet.signing.requiresPassword
    // A spend or reserve proof is signed with the spend key, which a
    // view-only wallet lacks: it makes payment proofs and checks the rest.
    val makes = kind == ProofKind.PAYMENT || !wallet.signing.isWatchOnly
    val shownMode = if (makes) mode else ProofMode.CHECK
    val signsWithSpendKey = shownMode == ProofMode.MAKE && kind != ProofKind.PAYMENT
    val account = accountInput.trim().toUIntOrNull()

    fun asked(change: () -> Unit) {
        change()
        question += 1
        made = null
        outcome = null
        error = null
    }

    val canRun = run {
        if (isWorking) return@run false
        if (shownMode == ProofMode.CHECK && proofInput.isBlank()) return@run false
        if (signsWithSpendKey && needsPassword && password.text.isEmpty()) return@run false
        when (kind) {
            ProofKind.PAYMENT -> txid.isNotBlank() && address.isNotBlank()
            ProofKind.SPEND -> txid.isNotBlank()
            ProofKind.RESERVE ->
                if (shownMode == ProofMode.CHECK) address.isNotBlank() else wholeWallet || (account != null && amount.isNotBlank())
        }
    }

    fun proceed() {
        val asked = question + 1
        asked {}
        val txidValue = txid.trim()
        val addressValue = address.trim()
        val proof = proofInput.trim()
        val passwordValue = if (signsWithSpendKey && needsPassword) password.text.toString() else null
        val reserve = if (wholeWallet) null else account?.let { MoneroReserve(it, amount.trim()) }
        val askedKind = kind
        val askedMode = shownMode
        scope.launch {
            isWorking = true
            try {
                if (askedMode == ProofMode.MAKE && askedKind != ProofKind.PAYMENT) {
                    val failure = app.authenticate(
                        DeviceAuthenticationAction.SEND,
                        AppLocalization.format("Authenticate to make a proof with %@", wallet.name),
                    )
                    if (failure != null) {
                        if (question == asked) error = failure
                        return@launch
                    }
                }
                val service = app.bridge.ready()
                var madeProof: String? = null
                var checked: ProofOutcome? = null
                when (askedKind to askedMode) {
                    ProofKind.PAYMENT to ProofMode.MAKE ->
                        madeProof = service.moneroTransactionProof(wallet.id, txidValue, addressValue, message)
                    ProofKind.PAYMENT to ProofMode.CHECK -> checked = ProofOutcome.Payment(
                        service.checkMoneroTransactionProof(chain, txidValue, addressValue, message, proof),
                    )
                    ProofKind.SPEND to ProofMode.MAKE ->
                        madeProof = service.moneroSpendProof(wallet.id, txidValue, message, passwordValue)
                    ProofKind.SPEND to ProofMode.CHECK ->
                        checked = ProofOutcome.Spend(service.checkMoneroSpendProof(chain, txidValue, message, proof))
                    ProofKind.RESERVE to ProofMode.MAKE ->
                        madeProof = service.moneroReserveProof(wallet.id, reserve, message, passwordValue)
                    ProofKind.RESERVE to ProofMode.CHECK -> checked = ProofOutcome.Reserve(
                        service.checkMoneroReserveProof(chain, addressValue, message, proof),
                    )
                }
                password.clearText()
                if (question == asked) {
                    made = madeProof
                    outcome = checked
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (question == asked) error = userErrorMessage(failure)
            } finally {
                isWorking = false
            }
        }
    }

    val monospace = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    val plainKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)

    @Composable
    fun Field(value: String, label: String, onChange: (String) -> Unit, keyboard: KeyboardOptions = plainKeyboard) {
        OutlinedTextField(
            value = value,
            onValueChange = { asked { onChange(it) } },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            textStyle = if (keyboard == plainKeyboard) monospace else MaterialTheme.typography.bodyLarge,
            keyboardOptions = keyboard,
            readOnly = isWorking,
        )
    }

    SpectraPage(title = WalletAction.PROOFS.title) {
        val kindLabel = AppLocalization.string("Proof")
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().semantics { contentDescription = kindLabel }) {
            ProofKind.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = kind == option,
                    onClick = { asked { kind = option } },
                    shape = SegmentedButtonDefaults.itemShape(index, ProofKind.entries.size),
                ) { Text(AppLocalization.string(option.key)) }
            }
        }
        if (makes) {
            val modeLabel = AppLocalization.string("Mode")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().semantics { contentDescription = modeLabel }) {
                ProofMode.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = mode == option,
                        onClick = { asked { mode = option } },
                        shape = SegmentedButtonDefaults.itemShape(index, ProofMode.entries.size),
                    ) { Text(AppLocalization.string(option.key)) }
                }
            }
        }
        when (kind) {
            ProofKind.PAYMENT -> ToolSection(
                footer = if (shownMode == ProofMode.MAKE) {
                    AppLocalization.string(
                        "To this wallet's own address the view key signs the proof; to another address only a transaction this device sent can be proved.",
                    )
                } else {
                    null
                },
            ) {
                Field(txid, AppLocalization.string("Transaction ID"), { txid = it })
                Field(address, AppLocalization.string("Address"), { address = it })
            }
            ProofKind.SPEND -> ToolSection(
                footer = if (shownMode == ProofMode.MAKE) {
                    AppLocalization.string("Proves that this wallet sent the transaction: each input's ring is signed with the spend key.")
                } else {
                    null
                },
            ) {
                Field(txid, AppLocalization.string("Transaction ID"), { txid = it })
            }
            ProofKind.RESERVE -> if (shownMode == ProofMode.MAKE) {
                ToolSection(
                    footer = AppLocalization.string(
                        "Proves what this wallet's unspent outputs hold, signed with the spend key. The proof lists their key images, so whoever checks it can see when they are spent.",
                    ),
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(true to "All Funds", false to "One Account").forEachIndexed { index, (option, key) ->
                            SegmentedButton(
                                selected = wholeWallet == option,
                                onClick = { asked { wholeWallet = option } },
                                shape = SegmentedButtonDefaults.itemShape(index, 2),
                            ) { Text(AppLocalization.string(key)) }
                        }
                    }
                    if (!wholeWallet) {
                        Field(
                            accountInput, AppLocalization.string("Account"), { accountInput = it },
                            KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        Field(
                            amount, AppLocalization.string("Amount"), { amount = it },
                            KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                    }
                }
            } else {
                ToolSection { Field(address, AppLocalization.string("Address"), { address = it }) }
            }
        }
        ToolSection(footer = AppLocalization.string("A proof holds only for the message it was made with.")) {
            Field(message, AppLocalization.string("Message (Optional)"), { message = it })
        }
        if (shownMode == ProofMode.CHECK) {
            ToolSection(title = AppLocalization.string("Proof")) {
                Field(proofInput, AppLocalization.string("Proof"), { proofInput = it })
            }
        } else if (signsWithSpendKey && needsPassword) {
            ToolSection { WalletPasswordField(password) }
        }
        ToolSection(
            footer = if (shownMode == ProofMode.CHECK) {
                AppLocalization.string("Checked against this network's daemon, as monero-wallet-cli checks proofs.")
            } else {
                null
            },
        ) {
            Button(onClick = { proceed() }, enabled = canRun, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
                    Text(AppLocalization.string(if (shownMode == ProofMode.MAKE) "Make Proof" else "Check Proof"))
                    if (isWorking) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
        }
        made?.let { proof ->
            ToolSection(title = AppLocalization.string("Proof")) {
                SelectionContainer { Text(proof, style = monospace) }
                CopyButton(value = proof, title = AppLocalization.string("Copy"))
            }
        }
        outcome?.let { result ->
            ToolSection {
                SpectraLabel(
                    text = AppLocalization.string(if (result.holds) "This proof holds." else "This proof does not hold."),
                    icon = if (result.holds) Icons.Outlined.Verified else Icons.Outlined.GppBad,
                    color = if (result.holds) SpectraColors.semantic.success else SpectraColors.semantic.failure,
                    style = MaterialTheme.typography.bodyLarge,
                )
                when (result) {
                    is ProofOutcome.Payment -> if (result.check.good) {
                        SpectraValueRow(
                            label = AppLocalization.string("Received"),
                            value = app.amounts.formattedNativeAmount(result.check.received, chain),
                        )
                        if (result.check.inPool) {
                            Text(AppLocalization.string("Pending Confirmation"), color = secondaryText)
                        } else {
                            SpectraValueRow(
                                label = AppLocalization.string("Confirmations"),
                                value = result.check.confirmations.toString(),
                            )
                        }
                    }
                    is ProofOutcome.Reserve -> if (result.check.good) {
                        SpectraValueRow(
                            label = AppLocalization.string("Holds"),
                            value = app.amounts.formattedNativeAmount(result.check.total, chain),
                        )
                        SpectraValueRow(
                            label = AppLocalization.string("Spent Since"),
                            value = app.amounts.formattedNativeAmount(result.check.spent, chain),
                        )
                    }
                    is ProofOutcome.Spend -> Unit
                }
            }
        }
        error?.let { WalletToolErrorSection(it) }
    }
}
