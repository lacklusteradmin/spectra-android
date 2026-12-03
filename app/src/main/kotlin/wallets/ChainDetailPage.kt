package com.precipite.spectra.wallets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.precipite.spectra.components.BadgeKind
import com.precipite.spectra.components.CoinBadge
import com.precipite.spectra.components.SpectraCard
import com.precipite.spectra.components.SpectraDivider
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraTagRow
import com.precipite.spectra.components.SpectraValueRow
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.color
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.entry
import com.precipite.spectra.models.title
import uniffi.spectra_core.Chain
import uniffi.spectra_core.ChainEntry

/**
 * What a chain is, for a reader, opened from the network's page in Add
 * Wallet. A testnet shows its mainnet's description, as core gives it.
 */
@Composable
internal fun ChainDetailPage(chain: Chain) {
    val entry = chain.entry
    SpectraPage(title = entry?.name ?: chain.displayName) {
        if (entry != null) {
            ChainHeroCard(entry)
            ChainIdentityCard(entry)
        }
    }
}

@Composable
private fun ChainHeroCard(entry: ChainEntry) {
    val tint = entry.color.color
    SpectraCard(elevated = true) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.Space.l),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m)) {
                CoinBadge(artworkName = entry.artworkName, fallbackText = entry.coinSymbol, color = tint, size = 52.dp, kind = BadgeKind.CHAIN)
                Text(entry.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
            }
            Text(entry.description, style = MaterialTheme.typography.bodyMedium, color = secondaryText)
            SpectraTagRow(entry.tags.map { it.title }, tint)
        }
    }
}

@Composable
private fun ChainIdentityCard(entry: ChainEntry) {
    SpectraCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.Space.l),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            SpectraValueRow(label = AppLocalization.string("Family"), value = entry.family, icon = Icons.Outlined.Link)
            SpectraDivider()
            SpectraValueRow(label = AppLocalization.string("Consensus"), value = entry.consensus, icon = Icons.Outlined.VerifiedUser)
            SpectraDivider()
            SpectraValueRow(label = AppLocalization.string("State Model"), value = entry.stateModel, icon = Icons.Outlined.Storage)
        }
    }
}
