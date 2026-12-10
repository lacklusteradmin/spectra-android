package com.precipite.spectra.staking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.components.BalanceText
import com.precipite.spectra.components.SpectraDetailCard
import com.precipite.spectra.components.SpectraDisclosure
import com.precipite.spectra.components.SpectraGap
import com.precipite.spectra.components.SpectraHintText
import com.precipite.spectra.components.SpectraLabel
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraRowGroup
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.WalletPasswordField
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.CoreReferenceTables
import com.precipite.spectra.models.coinSymbol
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.isNativeCoin
import com.precipite.spectra.models.isWatchOnly
import com.precipite.spectra.models.requiresPassword
import com.precipite.spectra.send.sendSigningConfirmationMessage
import com.precipite.spectra.settings.FormPickerRow
import uniffi.spectra_core.SendStage
import uniffi.spectra_core.StakingAction
import uniffi.spectra_core.StakingChainEntry
import uniffi.spectra_core.WalletState

/**
 * One wallet's staking: its positions, and staking from it. A wallet's page
 * opens it where core offers staking for the wallet's network; there is no
 * other way in.
 */
@Composable
internal fun WalletStakingView(wallet: WalletState) {
    val app = LocalAppState.current
    val chain = wallet.chainId
    val staking = remember(wallet.id) { StakingState(chain, app.bridge).also { it.selectWallet(wallet.id) } }
    var showsValidators by rememberSaveable { mutableStateOf(false) }
    var confirmsSigning by remember { mutableStateOf(false) }
    var confirmsBroadcast by remember { mutableStateOf(false) }

    val current = app.wallet(staking.walletId)
    val requiresPassword = current?.signing?.requiresPassword ?: true
    val isWatchOnly = current?.signing?.isWatchOnly == true
    // The wallet's balance of the network's coin, as its rows show it.
    val availableToStake = app.availableSendCoins(staking.walletId).firstOrNull { it.isNativeCoin }
        ?.let { app.amounts.formattedAssetAmount(it.amount, it.symbol, it.id) }
    // The wallets that can register a stake of this network: the user's
    // signing wallets on the network the rules name.
    val registrationNetwork = staking.rules.registrationWalletChain
    val registrationWallets = registrationNetwork?.let { network ->
        app.wallets.filter { it.chainId == network && !it.signing.isWatchOnly }
    }.orEmpty()
    val registering = staking.registeringWalletId
    val registrationRequiresPassword = registering != null && (app.wallet(registering)?.signing?.requiresPassword ?: true)

    LaunchedEffect(staking, staking.listAction) { staking.loadValidators() }
    LaunchedEffect(staking.walletId) { staking.loadWalletData() }
    LaunchedEffect(staking.session.id, staking.session.artifact?.revision) { staking.loadSavedArtifacts() }
    LaunchedEffect(staking.request?.id) { staking.request?.id?.let { staking.perform(it, app) } }
    LaunchedEffect(staking.session.artifact?.id, app.transactionRevision) { staking.session.refresh() }
    DisposableEffect(staking) { onDispose { staking.cancel() } }

    // A page over this one, drawn in its place rather than pushed: pushing
    // would dispose this page and the staking form and password it holds.
    if (showsValidators) {
        BackHandler { showsValidators = false }
        StakingValidatorPage(
            validators = staking.validators,
            isLoading = staking.isLoading,
            selected = staking.validatorId,
            onSelect = { staking.validatorId = it },
            onBack = { showsValidators = false },
        )
        return
    }

    SpectraPage(title = AppLocalization.string("Staking")) {
        CoreReferenceTables.stakingEntry(chain)?.let { Mechanics(it) }
        if (isWatchOnly) {
            SpectraHintText(AppLocalization.string("staking.watch_only"))
        } else if (requiresPassword) {
            // The one place the password is typed; every step reads it.
            SpectraDetailCard {
                WalletPasswordField(staking.password)
                SpectraHintText(AppLocalization.string("staking.password_once"))
            }
        }
        if (registrationRequiresPassword && registering != null) {
            // The registering wallet's password, typed apart from this
            // wallet's: each wallet has its own.
            SpectraDetailCard {
                WalletPasswordField(
                    staking.registrationPassword,
                    label = AppLocalization.format(
                        "staking.registration_password_format",
                        app.wallet(registering)?.name ?: registering,
                    ),
                )
                SpectraHintText(AppLocalization.string("staking.password_once"))
            }
        }
        if (staking.walletId.isNotEmpty()) {
            val progress = staking.session.progress
            if (progress != null) {
                StakingTransactionView(
                    staking = staking,
                    progress = progress,
                    registrationRequiresPassword = registrationRequiresPassword,
                    onSign = { confirmsSigning = true },
                    onBroadcast = { confirmsBroadcast = true },
                )
            } else {
                StakingPositionsView(
                    staking = staking,
                    canSign = current?.signing?.isWatchOnly == false,
                    requiresPassword = requiresPassword,
                    hidesBalances = app.preferences.hideBalances,
                )
                Preparation(
                    staking = staking,
                    canBuild = current?.signing?.isWatchOnly == false && !(requiresPassword && staking.password.text.isEmpty()) &&
                        !(registrationNetwork != null && staking.registrationWalletId.isEmpty()),
                    availableToStake = availableToStake,
                    registrationWallets = registrationWallets,
                    hidesBalances = app.preferences.hideBalances,
                    chooseValidator = { showsValidators = true },
                )
                SavedTransactions(staking)
            }
        }
    }

    if (confirmsSigning) {
        val artifact = staking.session.artifact
        val message = artifact?.let { staged ->
            staged.staking?.let { intent ->
                val action = listOfNotNull(intent.action.localizedTitle, intent.validatorId?.let { staking.validatorName(it) })
                    .joinToString(" · ")
                sendSigningConfirmationMessage(staged, app.amounts, action)
            }
        }
        // Confirm or cancel only: the page's password field, above, signs.
        AlertDialog(
            onDismissRequest = { confirmsSigning = false },
            title = { Text(AppLocalization.string("Sign this transaction?")) },
            text = { if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmsSigning = false
                        staking.begin(StakingState.Operation.Sign)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(AppLocalization.string("Sign Transaction")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmsSigning = false }) { Text(AppLocalization.string("Cancel")) }
            },
        )
    }
    if (confirmsBroadcast) {
        AlertDialog(
            onDismissRequest = { confirmsBroadcast = false },
            title = { Text(AppLocalization.string("Broadcast Transaction")) },
            text = { Text(AppLocalization.string("staking.broadcast_confirmation")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmsBroadcast = false
                        staking.begin(StakingState.Operation.Broadcast)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(AppLocalization.string("Broadcast Transaction")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmsBroadcast = false }) { Text(AppLocalization.string("Cancel")) }
            },
        )
    }
}

/** What staking means on this network: its mechanic, minimum, unbonding and how it works. */
@Composable
private fun Mechanics(entry: StakingChainEntry) {
    SpectraDetailCard(elevated = true) {
        Text(AppLocalization.string(entry.shortMechanic), style = MaterialTheme.typography.titleMedium)
        SpectraValueRow(label = AppLocalization.string("Minimum Stake"), value = AppLocalization.string(entry.minimumStake))
        SpectraValueRow(label = AppLocalization.string("Unbonding"), value = AppLocalization.string(entry.unbondingPeriod))
        SpectraDisclosure(title = AppLocalization.string("How it works")) {
            Text(AppLocalization.string(entry.explanation), style = MaterialTheme.typography.bodyMedium, color = secondaryText)
        }
    }
}

/** The action being prepared — a new stake, or one on a position — and building it. */
@Composable
private fun Preparation(
    staking: StakingState,
    canBuild: Boolean,
    availableToStake: String?,
    registrationWallets: List<WalletState>,
    hidesBalances: Boolean,
    chooseValidator: () -> Unit,
) {
    val enabled = !staking.isBusy
    val rules = staking.rules
    SpectraDetailCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(staking.action.localizedTitle, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (staking.positionId != null) {
                FilledTonalButton(onClick = { staking.startStake() }, enabled = enabled) {
                    Text(AppLocalization.string("staking.new_stake"))
                }
            }
        }
        staking.positionId?.let { position ->
            SelectionContainer {
                Text(position, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = secondaryText)
            }
        }
        if (rules.validatorRequired) {
            OutlinedTextField(
                value = staking.validatorId,
                onValueChange = { staking.validatorId = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                label = {
                    Text(
                        AppLocalization.string(
                            if (staking.action == StakingAction.DELEGATE_VOTE) {
                                "staking.vote_delegate_identifier"
                            } else {
                                "staking.validator_identifier"
                            },
                        ),
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            staking.validatorName(staking.validatorId)?.let { name ->
                SpectraLabel(
                    text = name,
                    icon = Icons.Outlined.Verified,
                    color = MaterialTheme.colorScheme.onSurface,
                    iconColor = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            FilledTonalButton(onClick = chooseValidator, enabled = enabled) {
                Text(
                    AppLocalization.string(
                        if (staking.action == StakingAction.DELEGATE_VOTE) "staking.choose_vote_delegate" else "staking.choose_validator",
                    ),
                )
            }
        }
        if (rules.amountAllowed) {
            OutlinedTextField(
                value = staking.amount,
                onValueChange = { staking.amount = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                label = { Text(AppLocalization.string(if (rules.amountRequired) "Amount" else "staking.optional_amount")) },
                suffix = { Text(staking.chain.coinSymbol, color = secondaryText) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            // What there is to stake. No Max: what a stake must leave for its
            // fee and the network's reserve differs by network, and core does
            // not yet answer it, so the figure is the user's.
            if (staking.action == StakingAction.STAKE && availableToStake != null) {
                BalanceText(
                    text = availableToStake,
                    isHidden = hidesBalances,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText,
                    sentence = { AppLocalization.format("Available: %@", it) },
                )
            }
            if (!rules.amountRequired) SpectraHintText(AppLocalization.string("staking.full_withdrawal"))
        }
        rules.registrationWalletChain?.let { network ->
            // The wallet that registers a stake on another network, chosen
            // from the user's own.
            if (registrationWallets.isEmpty()) {
                Text(
                    AppLocalization.format("staking.registration_wallet_missing_format", network.displayName),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                FormPickerRow(
                    label = AppLocalization.string("staking.registration_wallet"),
                    options = listOf<WalletState?>(null) + registrationWallets,
                    selected = registrationWallets.firstOrNull { it.id == staking.registrationWalletId },
                    optionTitle = { it?.name ?: AppLocalization.string("staking.choose_registration_wallet") },
                    onSelect = { staking.registrationWalletId = it?.id ?: "" },
                    enabled = enabled,
                )
            }
            SpectraHintText(AppLocalization.format("staking.registration_wallet_help_format", network.displayName))
        }
        if (rules.lockupRequired) {
            OutlinedTextField(
                value = staking.lockupSeconds,
                onValueChange = { staking.lockupSeconds = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled,
                label = { Text(AppLocalization.string("staking.dissolve_delay")) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            SpectraHintText(AppLocalization.string("staking.dissolve_delay_help"))
        }
        SpectraHintText(AppLocalization.string("staking.build_explanation"))
        Button(
            onClick = { staking.begin(StakingState.Operation.Build) },
            enabled = enabled && canBuild,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(18.dp))
            SpectraGap()
            Text(AppLocalization.string("Build Transaction"))
        }
        if (staking.isBusy) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp).align(Alignment.CenterHorizontally), strokeWidth = 2.5.dp)
        }
        staking.stepError?.let { StakingErrorText(it) }
    }
}

/** Reviews built or signed earlier on this network, to resume. */
@Composable
private fun SavedTransactions(staking: StakingState) {
    if (staking.savedArtifacts.isEmpty()) return
    SpectraRowGroup(
        items = staking.savedArtifacts,
        title = AppLocalization.string("staking.saved_transactions"),
        dividerInset = SpectraLayout.rowHorizontal,
    ) { saved ->
        Column(
            modifier = Modifier
                .clickable(enabled = !staking.isBusy) { staking.begin(StakingState.Operation.Resume(saved.id)) }
                .spectraRowPadding(),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs),
        ) {
            Text(
                saved.staking?.action?.localizedTitle ?: AppLocalization.string("Staking"),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                AmountPresentation.exactAmount(saved.amount, saved.symbol),
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
            )
            Text(
                AppLocalization.string(if (saved.stage == SendStage.PREPARED) "Awaiting signing" else "Signed"),
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
            )
        }
    }
}
