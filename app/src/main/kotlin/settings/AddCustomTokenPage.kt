package com.precipite.spectra.settings

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Route
import com.precipite.spectra.app.Routes
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraStepper
import com.precipite.spectra.components.breakableAnywhere
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.ChainCatalog
import com.precipite.spectra.models.CoreReferenceTables
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.entry
import kotlinx.coroutines.launch
import uniffi.spectra_core.Chain
import uniffi.spectra_core.TokenDeploymentEntry
import uniffi.spectra_core.TokenStandard

/**
 * Teaching the wallet a token the catalog does not ship, or editing one it
 * was taught. A token keeps the network and protocol it was added under; one
 * a wallet [held] takes them, its contract and its places from the network,
 * and only its name, symbol and price sources are the user's to give.
 */
@Composable
internal fun AddCustomTokenPage(route: Route, editing: TokenDeploymentEntry?, held: Routes.AddHeldToken?) {
    val tokens = LocalAppState.current.tokenPreferences
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var selectedChain by rememberSaveable {
        mutableStateOf(if (editing != null) editing.hostingChain else held?.chain ?: ChainCatalog.tokenHostingChains.firstOrNull())
    }
    // The protocol the token is added under. Chosen, not guessed, where the
    // network has several: an ERC-20 and a BEP-20 contract look alike, and a
    // TRC-10 ID is not a TRC-20 address.
    var selectedStandard by rememberSaveable { mutableStateOf(editing?.tokenStandard ?: held?.token?.standard) }
    var symbolInput by rememberSaveable { mutableStateOf(editing?.symbol ?: "") }
    var nameInput by rememberSaveable { mutableStateOf(editing?.name ?: "") }
    var identifierInput by rememberSaveable { mutableStateOf(editing?.contract ?: held?.token?.contract ?: "") }
    var coingeckoIdInput by rememberSaveable { mutableStateOf(editing?.coingeckoId ?: "") }
    var coinpaprikaIdInput by rememberSaveable { mutableStateOf(editing?.coinpaprikaId ?: "") }
    var decimalsInput by rememberSaveable {
        mutableStateOf(editing?.decimals?.toLong() ?: held?.token?.decimals?.toLong() ?: 6L)
    }
    var formMessage by rememberSaveable {
        mutableStateOf(
            if (editing != null && editing.hostingChain == null) AppLocalization.string("That network cannot hold tokens.") else null,
        )
    }
    var isSaving by remember { mutableStateOf(false) }

    // The protocols the selected network supports, in the catalog's order.
    val standards = selectedChain?.entry?.tokenStandards ?: emptyList()
    // The chosen protocol: the network's only one, or the one picked.
    val standard = if (standards.size == 1) standards.first() else standards.firstOrNull { it.standard == selectedStandard }
    // What the chosen protocol identifies a token by.
    val identifierPrompt = standard?.identifierPrompt ?: "Token Identifier"
    // The places the chosen protocol gives every token, if it fixes them.
    val fixedDecimals = standard?.fixedDecimals
    val maxDecimals = CoreReferenceTables.bounds.maxTokenDecimals.toLong()
    val canSave = !isSaving && selectedChain != null && (editing != null || standard != null)

    fun save() {
        val chain = selectedChain ?: return
        isSaving = true
        scope.launch {
            formMessage = tokens.addCustom(
                chain = chain,
                standard = standard?.standard,
                symbol = symbolInput,
                name = nameInput,
                contractAddress = identifierInput,
                coingeckoId = coingeckoIdInput,
                coinpaprikaId = coinpaprikaIdInput,
                decimals = if (fixedDecimals == null) decimalsInput.toUInt() else null,
                editing = editing,
            )
            isSaving = false
            if (formMessage == null) navigator.dismiss(route)
        }
    }

    SpectraPage(
        title = AppLocalization.string(if (editing == null) "New Token" else "Edit Token"),
        actions = {
            TextButton(onClick = ::save, enabled = canSave) { Text(AppLocalization.string("Save")) }
        },
    ) {
        FormSection(
            title = AppLocalization.string("Network"),
            footer = if (editing == null && held == null && standards.size > 1) {
                AppLocalization.string("This network has more than one token standard. Choose the one the token was issued under.")
            } else {
                null
            },
        ) {
            val fixedIdentity = editing?.let { Triple(it.chainId, it.tokenStandard, it.contract) }
                ?: held?.let { Triple(it.chain, it.token.standard, it.token.contract) }
            if (fixedIdentity != null) {
                val (chain, fixedStandard, contract) = fixedIdentity
                row { FormValueRow(AppLocalization.string("Network"), chain.displayName) }
                row { FormValueRow(AppLocalization.string("Standard"), fixedStandard?.displayName ?: "") }
                row {
                    SelectionContainer(Modifier.spectraRowPadding()) {
                        Text(
                            breakableAnywhere(contract),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = secondaryText,
                        )
                    }
                }
            } else {
                row {
                    FormPickerRow(
                        label = AppLocalization.string("Network"),
                        options = listOf<Chain?>(null) + ChainCatalog.tokenHostingChains,
                        selected = selectedChain,
                        optionTitle = { it?.displayName ?: AppLocalization.string("Select a chain") },
                        onSelect = { chain ->
                            // Another network's protocols are not this one's.
                            if (chain != selectedChain) selectedStandard = null
                            selectedChain = chain
                        },
                        modifier = Modifier.formStepperPadding(),
                        enabled = !isSaving,
                    )
                }
                if (standards.size > 1) {
                    row {
                        FormPickerRow(
                            label = AppLocalization.string("Standard"),
                            options = listOf<TokenStandard?>(null) + standards.map { it.standard },
                            selected = selectedStandard,
                            optionTitle = { it?.displayName ?: AppLocalization.string("Select a standard") },
                            onSelect = { selectedStandard = it },
                            enabled = !isSaving,
                        )
                    }
                } else {
                    standards.firstOrNull()?.let { only ->
                        row { FormValueRow(AppLocalization.string("Standard"), only.standard.displayName) }
                    }
                }
                row {
                    FormTextFieldRow(
                        value = identifierInput,
                        onValueChange = { identifierInput = it },
                        label = AppLocalization.string(identifierPrompt),
                        enabled = !isSaving,
                        imeAction = ImeAction.Next,
                    )
                }
            }
        }
        FormSection(title = AppLocalization.string("Token Details")) {
            row {
                FormTextFieldRow(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = AppLocalization.string("Name"),
                    enabled = !isSaving,
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrect = true,
                    imeAction = ImeAction.Next,
                )
            }
            row {
                FormTextFieldRow(
                    value = symbolInput,
                    onValueChange = { symbolInput = it },
                    label = AppLocalization.string("Symbol"),
                    enabled = !isSaving,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Next,
                )
            }
            if (fixedDecimals != null) {
                // The network's protocol fixes the places; there is nothing to choose.
                row {
                    FormTextRow(
                        AppLocalization.formatCount("Token Supports: %lld decimals", fixedDecimals.toLong(), fixedDecimals.toLong()),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                row {
                    SpectraStepper(
                        text = AppLocalization.formatCount("Token Supports: %lld decimals", decimalsInput, decimalsInput),
                        value = decimalsInput.toDouble(),
                        range = 0.0..maxDecimals.toDouble(),
                        onValueChange = { decimalsInput = it.toLong() },
                        enabled = !isSaving,
                    )
                }
            }
        }
        FormSection(
            title = AppLocalization.string("Price Sources"),
            footer = AppLocalization.string("Both price sources are optional. Use the provider's token ID, not its website URL."),
        ) {
            row {
                FormTextFieldRow(
                    value = coingeckoIdInput,
                    onValueChange = { coingeckoIdInput = it },
                    label = AppLocalization.string("CoinGecko ID (Optional)"),
                    enabled = !isSaving,
                    imeAction = ImeAction.Next,
                )
            }
            row {
                FormTextFieldRow(
                    value = coinpaprikaIdInput,
                    onValueChange = { coinpaprikaIdInput = it },
                    label = AppLocalization.string("CoinPaprika ID (Optional)"),
                    enabled = !isSaving,
                )
            }
        }
        formMessage?.let { message -> FormSection { row { FormErrorRow(message) } } }
    }
}
