package com.precipite.spectra.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import com.precipite.spectra.components.CopyRow
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraRowSection
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.breakableAnywhere
import com.precipite.spectra.components.readableAddress
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.coinSymbol
import uniffi.spectra_core.Chain
import uniffi.spectra_core.MoneroPaymentProof

/**
 * The proof of a Monero payment, as core derives and checks it: the
 * transaction, its key and each address it paid. A recipient, or anyone
 * they show it to, checks their own with monero-wallet-cli's `check_tx_key`.
 */
@Composable
internal fun PaymentProofScreen(proof: MoneroPaymentProof, chain: Chain) {
    SpectraPage(title = AppLocalization.string("Payment Proof")) {
        SpectraRowSection(
            footer = AppLocalization.string(
                "Anyone with the transaction, its key and an address can see what that address received, and nothing else about the wallet. Share them only with whoever needs to check the payment.",
            ),
            dividerInset = SpectraLayout.rowHorizontal,
        ) {
            row { ProofCopyRow(AppLocalization.string("Transaction ID"), proof.txid) }
            row { ProofCopyRow(AppLocalization.string("Transaction Key"), proof.txKey) }
        }
        proof.payments.forEachIndexed { index, payment ->
            SpectraRowSection(
                footer = if (index == proof.payments.lastIndex) {
                    AppLocalization.string(
                        "Any Monero wallet checks each payment with its transaction-key check, such as these commands in monero-wallet-cli.",
                    )
                } else {
                    null
                },
                dividerInset = SpectraLayout.rowHorizontal,
            ) {
                row { ProofCopyRow(AppLocalization.string("Address"), payment.address, shown = readableAddress(payment.address, chain)) }
                row {
                    SpectraValueRow(
                        label = AppLocalization.string("Proves"),
                        value = AmountPresentation.exactAmount(payment.amount, chain.coinSymbol),
                        modifier = Modifier.spectraRowPadding(),
                    )
                }
                row {
                    ProofCopyRow(
                        AppLocalization.string("Command"),
                        "check_tx_key ${proof.txid} ${proof.txKey} ${payment.address}",
                    )
                }
            }
        }
    }
}

/**
 * A value copied whole: a key or a command cut in the middle cannot be read
 * back or checked against what was pasted. It shows [shown], else the value
 * itself.
 */
@Composable
private fun ProofCopyRow(title: String, value: String, shown: AnnotatedString? = null) {
    CopyRow(value = value) {
        Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = secondaryText)
            Text(
                shown ?: AnnotatedString(breakableAnywhere(value)),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.semantics { contentDescription = value },
            )
        }
    }
}
