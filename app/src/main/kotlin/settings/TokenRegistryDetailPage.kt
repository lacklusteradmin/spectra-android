package com.precipite.spectra.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Routes
import com.precipite.spectra.components.CoinBadge
import com.precipite.spectra.components.SourceLabel
import com.precipite.spectra.components.SpectraCard
import com.precipite.spectra.components.SpectraDetailCard
import com.precipite.spectra.components.SpectraDivider
import com.precipite.spectra.components.SpectraGap
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraTagRow
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.title
import uniffi.spectra_core.KnownToken

/**
 * One known token: what it is, its price sources, every network it is on,
 * and editing and removal for a custom one. Opened from the known-token list
 * and from an asset group on Home.
 */
@Composable
internal fun TokenRegistryDetailPage(route: Routes.TokenDetail) {
    val tokens = LocalAppState.current.tokenPreferences
    val navigator = LocalNavigator.current
    val entry = tokens.tokens.firstOrNull { it.tokenId == route.tokenId }
    var isShowingRemoveConfirmation by remember { mutableStateOf(false) }
    // Leave once the token is gone — removed here, or by a reset — but not
    // for a list that has not loaded yet.
    var hadEntries by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(entry == null) {
        if (entry != null) {
            hadEntries = true
        } else if (hadEntries) {
            navigator.dismiss(route)
        }
    }
    LaunchedEffect(Unit) { tokens.error = null }

    if (entry == null) {
        SpectraPage(title = "") {
            UnavailableContent(AppLocalization.string("Token Not Found"), Icons.AutoMirrored.Outlined.HelpOutline)
        }
        return
    }
    SpectraPage(
        title = entry.symbol,
        actions = {
            if (!entry.isBuiltIn) {
                TextButton(onClick = { navigator.push(SettingsRoute.TokenForm(entry.deployments[0])) }) {
                    Text(AppLocalization.string("Edit"))
                }
            }
        },
    ) {
        HeroCard(entry)
        if (entry.supply.isNotEmpty()) CirculationCard(entry.supply)
        tokens.error?.let { DismissibleErrorNotice(it, onDismiss = { tokens.error = null }) }
        SpectraDetailCard(title = AppLocalization.string("Price Sources")) {
            ProviderRow("CoinGecko", entry.coingeckoId)
            SpectraDivider()
            ProviderRow("CoinPaprika", entry.coinpaprikaId)
        }
        SpectraDetailCard(title = AppLocalization.string("Networks")) {
            entry.deployments.forEachIndexed { index, network ->
                TokenRegistryNetworkRow(network)
                if (index < entry.deployments.lastIndex) SpectraDivider()
            }
        }
        if (!entry.isBuiltIn) {
            OutlinedButton(
                onClick = { isShowingRemoveConfirmation = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                SpectraGap()
                Text(AppLocalization.string("Remove Token"))
            }
        }
    }
    if (isShowingRemoveConfirmation) {
        AlertDialog(
            onDismissRequest = { isShowingRemoveConfirmation = false },
            title = { Text(AppLocalization.string("Remove Token")) },
            text = { Text(AppLocalization.string("This custom token will be removed and will no longer appear in your portfolio.")) },
            confirmButton = {
                TextButton(onClick = {
                    isShowingRemoveConfirmation = false
                    tokens.removeCustom(entry.deployments[0])
                }) { Text(AppLocalization.string("Remove"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { isShowingRemoveConfirmation = false }) { Text(AppLocalization.string("Cancel")) }
            },
        )
    }
}

@Composable
private fun HeroCard(token: KnownToken) {
    val tint = token.badgeTint
    SpectraCard(elevated = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.cardPadding),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
            ) {
                CoinBadge(token.artworkName, token.fallbackMark, tint, size = 52.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
                    Text(token.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        token.symbol,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        color = secondaryText,
                    )
                }
                SourceLabel(token.isBuiltIn)
            }
            if (token.description.isNotEmpty()) {
                Text(token.description, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            }
            if (token.tags.isNotEmpty()) SpectraTagRow(token.tags.map { it.title }, tint)
        }
    }
}

/** How the coin's supply is bounded, where the catalog states a model. */
@Composable
private fun CirculationCard(supply: String) {
    SpectraCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.cardPadding),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
                Icon(
                    Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    AppLocalization.string("Circulation Model"),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            Text(
                supply,
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryText,
                modifier = Modifier.padding(start = SpectraLayout.Space.xl + SpectraLayout.Space.xs),
            )
        }
    }
}

/** A price provider's id for the token, or that none is set. */
@Composable
private fun ProviderRow(name: String, id: String) {
    SelectionContainer {
        SpectraValueRow(
            label = name,
            value = id.ifEmpty { AppLocalization.string("Not Configured") },
            valueColor = if (id.isEmpty()) secondaryText else MaterialTheme.colorScheme.onSurface,
        )
    }
}
