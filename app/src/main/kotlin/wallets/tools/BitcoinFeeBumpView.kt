package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.Route
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.coinSymbol
import com.precipite.spectra.models.displayName
import com.precipite.spectra.send.FurtherRecipientRows
import uniffi.spectra_core.SendArtifact
import uniffi.spectra_core.UnspentOutput
import uniffi.spectra_core.WalletState
import uniffi.spectra_core.displayAddress

/**
 * Speeding up or cancelling the pending Bitcoin send [transactionId], which
 * this wallet signed and pays [feeRate] sat/vB now.
 */
internal data class BitcoinReplacementRoute(
    val walletId: String,
    val transactionId: String,
    val feeRate: String,
    val cancel: Boolean,
) : Route

/** Speeding up the transaction paying [coin], which has not confirmed, by a child that spends it. */
internal data class ChildPaysForParentRoute(val walletId: String, val coin: UnspentOutput) : Route

/**
 * A replacement of a pending Bitcoin send at a higher fee rate: a speed-up
 * pays the same recipients, a cancel pays everything back to the wallet.
 * Core refuses a rate that does not pay enough more, and says how much is
 * enough; the transaction it builds is signed and broadcast through the
 * stages.
 */
@Composable
internal fun BitcoinReplacementView(wallet: WalletState, route: BitcoinReplacementRoute) {
    val app = LocalAppState.current
    var feeRate by rememberSaveable { mutableStateOf("") }
    WalletOperationPage(
        wallet = wallet,
        title = AppLocalization.string(if (route.cancel) "Cancel This Transaction" else "Speed Up This Transaction"),
        authenticationReason = AppLocalization.string("Authorize transaction signing"),
        submittedText = AppLocalization.format("Waiting for %@ to confirm this send.", wallet.chainId.displayName),
        formIsComplete = feeRate.isNotBlank(),
        build = {
            app.bridge.ready().buildBitcoinReplacement(
                route.transactionId,
                AmountPresentation.canonicalDecimalInput(feeRate),
                route.cancel,
            )
        },
        fields = {
            ToolSection(
                footer = AppLocalization.string(
                    "A speed-up pays the same recipients at a higher fee rate. A cancel pays everything this send spent back to this wallet.",
                ),
            ) {
                Text(
                    AppLocalization.format("Pays %@ sat/vB now.", AmountPresentation.localizedDecimal(route.feeRate)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FeeRateField(AppLocalization.string("New Fee Rate (sat/vB)"), feeRate) { feeRate = it }
            }
        },
    ) { artifact -> if (artifact != null) BuiltPaymentSummary(artifact) }
}

/**
 * A child of the unconfirmed transaction paying [coin]: it spends the coin
 * back to the wallet at a fee that brings the two to the rate given, so a
 * miner takes both. Core refuses a coin it cannot spend this way.
 */
@Composable
internal fun ChildPaysForParentView(wallet: WalletState, coin: UnspentOutput) {
    val app = LocalAppState.current
    var feeRate by rememberSaveable { mutableStateOf("") }
    WalletOperationPage(
        wallet = wallet,
        title = AppLocalization.string("Speed Up With a Child Transaction"),
        authenticationReason = AppLocalization.string("Authorize transaction signing"),
        submittedText = AppLocalization.format("Waiting for %@ to confirm this send.", wallet.chainId.displayName),
        formIsComplete = feeRate.isNotBlank(),
        build = {
            app.bridge.ready().buildBitcoinChildPaysForParent(
                wallet.id,
                coin.txid,
                coin.vout,
                AmountPresentation.canonicalDecimalInput(feeRate),
            )
        },
        fields = {
            ToolSection(
                footer = AppLocalization.string(
                    "A child transaction spends this coin at a fee that lifts the transaction paying it to the rate given.",
                ),
            ) {
                SpectraValueRow(
                    label = AppLocalization.string("Amount"),
                    value = AmountPresentation.exactAmount(coin.amount, wallet.chainId.coinSymbol),
                )
                IdentifierText(coin.outpoint)
                FeeRateField(AppLocalization.string("Fee Rate (sat/vB)"), feeRate) { feeRate = it }
            }
        },
    ) { artifact -> if (artifact != null) BuiltPaymentSummary(artifact) }
}

/** A rate in sat/vB, typed with the device's decimal separator. */
@Composable
private fun FeeRateField(title: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(title) },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
    )
}

/** Whom the built transaction pays, and how much: the first recipient, then any after it. */
@Composable
private fun BuiltPaymentSummary(artifact: SendArtifact) {
    ToolSection {
        IdentifierValueRow(AppLocalization.string("To"), displayAddress(artifact.chainId, artifact.recipient))
        SpectraValueRow(
            label = AppLocalization.string("Amount"),
            value = AmountPresentation.exactAmount(artifact.amount, artifact.symbol),
        )
        FurtherRecipientRows(artifact.chainId, artifact.symbol, artifact.additionalPayments)
    }
}
