package com.precipite.spectra.send

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.AppState
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.rethrowIfCancellation
import com.precipite.spectra.components.AddressEntryRow
import com.precipite.spectra.components.SpectraCard
import com.precipite.spectra.components.SpectraDivider
import com.precipite.spectra.components.SpectraGap
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraLoadingRow
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.userErrorMessage
import uniffi.spectra_core.AssetHolding
import uniffi.spectra_core.CoinOutpoint
import uniffi.spectra_core.FeePriority
import uniffi.spectra_core.SendOptionsOffered
import uniffi.spectra_core.SendPayment
import uniffi.spectra_core.UnspentOutput

/**
 * A send's options beside its first recipient and amount: a Bitcoin
 * network's fee rate and the coins it spends, Monero's fee priority, and the
 * recipients either pays after the first. Each is offered where [offered],
 * core's answer for the network, says so. Core builds the send from them and
 * refuses a coin or a payment it cannot honour; the built transaction's
 * review states the exact fee and what leaves the wallet.
 */
@Composable
internal fun SendOptionsCard(app: AppState, coin: AssetHolding, offered: SendOptionsOffered) {
    val flow = app.sendFlow
    var isChoosingCoins by rememberSaveable { mutableStateOf(false) }
    SpectraCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.Space.l),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            if (offered.feeRate) OutlinedTextField(
                value = flow.utxoFeeRate,
                onValueChange = { flow.utxoFeeRate = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(AppLocalization.string("Fee Rate (sat/vB)")) },
                placeholder = { Text(AppLocalization.string("Network Rate")) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            )
            if (offered.feePriority) FeePriorityChoice(flow.feePriority) { flow.feePriority = it }
            if (offered.coins) Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SpectraLayout.rowMinHeight)
                    .clickable(role = Role.Button) { isChoosingCoins = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
            ) {
                Text(AppLocalization.string("Choose Coins"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    if (flow.chosenCoins.isEmpty()) {
                        AppLocalization.string("Wallet Chooses")
                    } else {
                        AppLocalization.format("Coins Chosen: %lld", flow.chosenCoins.size)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryText,
                    textAlign = TextAlign.End,
                )
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = secondaryText)
            }
            if (offered.furtherRecipients) {
                if (offered.feeRate || offered.feePriority || offered.coins) SpectraDivider()
                FurtherRecipientFields(app, coin)
            }
        }
    }
    if (isChoosingCoins) {
        CoinChoiceSheet(
            app = app,
            walletId = flow.walletId,
            symbol = coin.symbol,
            chosen = flow.chosenCoins,
            onChosenChange = { flow.chosenCoins = it },
            onDismiss = { isChoosingCoins = false },
        )
    }
}

/** The daemon's rate for each of wallet2's four priorities; the quote prices Normal. */
@Composable
private fun FeePriorityChoice(selected: FeePriority, onSelect: (FeePriority) -> Unit) {
    val priorities = listOf(FeePriority.SLOW, FeePriority.NORMAL, FeePriority.FAST, FeePriority.FASTEST)
    val label = AppLocalization.string("Fee Priority")
    Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().semantics { contentDescription = label }) {
            priorities.forEachIndexed { index, priority ->
                SegmentedButton(
                    selected = selected == priority,
                    onClick = { onSelect(priority) },
                    shape = SegmentedButtonDefaults.itemShape(index, priorities.size),
                ) { Text(priority.title, maxLines = 1) }
            }
        }
    }
}

/** A fee priority as the composer names it. */
internal val FeePriority.title: String
    get() = when (this) {
        FeePriority.SLOW -> AppLocalization.string("Slow")
        FeePriority.NORMAL -> AppLocalization.string("Normal")
        FeePriority.FAST -> AppLocalization.string("Fast")
        FeePriority.FASTEST -> AppLocalization.string("Fastest")
    }

/** The recipients paid after the first: each an address and an amount, added and removed by row. */
@Composable
private fun FurtherRecipientFields(app: AppState, coin: AssetHolding) {
    val flow = app.sendFlow
    fun edit(index: Int, change: (SendPayment) -> SendPayment) {
        flow.furtherRecipients = flow.furtherRecipients.mapIndexed { at, payment -> if (at == index) change(payment) else payment }
    }
    Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m)) {
        SendComposerSectionLabel(AppLocalization.string("Further Recipients"))
        flow.furtherRecipients.forEachIndexed { index, payment ->
            if (index > 0) SpectraDivider()
            Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
                AddressEntryRow(
                    title = AppLocalization.string("Recipient address"),
                    text = payment.address,
                    onTextChange = { address -> edit(index) { it.copy(address = address) } },
                    chain = coin.chainId,
                    contacts = app.sendAddressBookEntries,
                )
                OutlinedTextField(
                    value = payment.amount,
                    onValueChange = { amount -> edit(index) { it.copy(amount = amount) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(AppLocalization.string("Amount")) },
                    suffix = { Text(coin.symbol, color = secondaryText) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                )
                TextButton(
                    onClick = { flow.furtherRecipients = flow.furtherRecipients.filterIndexed { at, _ -> at != index } },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(AppLocalization.string("Remove Recipient")) }
            }
        }
        FilledTonalButton(
            onClick = { flow.furtherRecipients = flow.furtherRecipients + SendPayment(address = "", amount = "") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            SpectraGap()
            Text(AppLocalization.string("Add Recipient"))
        }
    }
}

/**
 * The wallet's coins a send may be told to spend, as core reads them when
 * the sheet opens, each checked to spend it; Wallet Chooses clears them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoinChoiceSheet(
    app: AppState,
    walletId: String,
    symbol: String,
    chosen: List<CoinOutpoint>,
    onChosenChange: (List<CoinOutpoint>) -> Unit,
    onDismiss: () -> Unit,
) {
    var coins by remember(walletId) { mutableStateOf<List<UnspentOutput>?>(null) }
    var error by remember(walletId) { mutableStateOf<String?>(null) }
    LaunchedEffect(walletId) {
        try {
            coins = choosableCoins(app.bridge.ready().walletCoins(walletId).outputs)
        } catch (failure: Exception) {
            failure.rethrowIfCancellation()
            error = userErrorMessage(failure)
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpectraLayout.screenHorizontal)
                .padding(bottom = SpectraLayout.screenBottom)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(AppLocalization.string("Choose Coins"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(AppLocalization.string("Done")) }
            }
            ChoiceRow(selected = chosen.isEmpty(), isCheckbox = false, onClick = { onChosenChange(emptyList()) }) {
                Text(AppLocalization.string("Wallet Chooses"), style = MaterialTheme.typography.bodyLarge)
            }
            SpectraDivider()
            val listed = coins
            when {
                error != null -> Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                listed == null -> SpectraLoadingRow(title = AppLocalization.string("Loading"))
                listed.isEmpty() -> Text(
                    AppLocalization.string("No unspent coins."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryText,
                )
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs)) {
                    items(listed, key = { "${it.txid}:${it.vout}" }) { output ->
                        val outpoint = CoinOutpoint(txid = output.txid, vout = output.vout)
                        val isChosen = outpoint in chosen
                        ChoiceRow(
                            selected = isChosen,
                            isCheckbox = true,
                            onClick = { onChosenChange(if (isChosen) chosen - outpoint else chosen + outpoint) },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
                                Text(
                                    AmountPresentation.exactAmount(output.amount, symbol),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                                Text(
                                    "${output.txid}:${output.vout}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.MiddleEllipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One choice in the sheet: the whole row toggles it. */
@Composable
private fun ChoiceRow(selected: Boolean, isCheckbox: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SpectraLayout.rowMinHeight)
            .clickable(role = if (isCheckbox) Role.Checkbox else Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        if (isCheckbox) Checkbox(checked = selected, onCheckedChange = null) else RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.weight(1f)) { content() }
    }
}

/**
 * The coins a send may be told to spend: none core holds back (still
 * maturing, carrying an inscription or another asset, or not listed by the
 * Ordinals indexer), and none the user froze.
 */
internal fun choosableCoins(outputs: List<UnspentOutput>): List<UnspentOutput> =
    outputs.filter { it.hold == null && !it.frozen }
