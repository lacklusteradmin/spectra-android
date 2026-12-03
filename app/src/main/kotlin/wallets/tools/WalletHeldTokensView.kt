package com.precipite.spectra.wallets.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Routes
import com.precipite.spectra.components.BalanceText
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.wallets.title
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletHeldToken
import uniffi.spectra_core.WalletState

/**
 * Every token the wallet's address holds, as core reads it from the
 * network's indexer, and adding one the token list lacks. Core marks each
 * token the list tracks; an untracked one is named by its contract alone,
 * and its name and symbol are the user's to give.
 */
@Composable
internal fun WalletHeldTokensView(wallet: WalletState) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    val tokens = remember(wallet.id) { ToolRead<List<WalletHeldToken>>() }
    suspend fun load() = tokens.load { app.bridge.ready().walletHeldTokens(wallet.id) }
    // Read again once a token is added, so it reads as tracked.
    LaunchedEffect(wallet.id, app.tokenPreferences.tokens.size) { load() }

    SpectraPage(title = WalletAction.HELD_TOKENS.title, onRefresh = { load() }) {
        ToolReadSections(tokens) { held ->
            if (held.isEmpty()) {
                WalletToolEmptySection(AppLocalization.string("This address holds no tokens."))
            } else {
                ToolListSection(
                    items = held,
                    footer = AppLocalization.string(
                        "A token not in Known Tokens is shown by its contract: anyone can send a token that calls itself anything. Add one you recognize to see its balance in the wallet.",
                    ),
                ) { token ->
                    HeldTokenRow(token) { navigator.push(Routes.AddHeldToken(wallet.chainId, token)) }
                }
            }
        }
    }
}

@Composable
private fun HeldTokenRow(token: WalletHeldToken, add: () -> Unit) {
    Column(modifier = Modifier.spectraRowPadding(), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (token.isTracked) token.symbol else AppLocalization.string("Unknown Token"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (token.isTracked) MaterialTheme.colorScheme.onSurface else secondaryText,
            )
            BalanceText(
                text = AmountPresentation.localizedDecimal(token.balance),
                isHidden = LocalAppState.current.preferences.hideBalances,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            )
        }
        SelectionContainer { IdentifierText(token.contract) }
        if (!token.isTracked) {
            ToolRowButton(text = AppLocalization.string("Add to Known Tokens"), onClick = add)
        }
    }
}
