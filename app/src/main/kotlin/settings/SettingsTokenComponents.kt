package com.precipite.spectra.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.precipite.spectra.components.CoinBadge
import com.precipite.spectra.components.SourceLabel
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.breakableAnywhere
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.color
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.entry
import com.precipite.spectra.models.hostsTokens
import uniffi.spectra_core.Chain
import uniffi.spectra_core.KnownToken
import uniffi.spectra_core.TokenDeploymentEntry

/** The chain hosting this token, when its network can hold tokens. */
internal val TokenDeploymentEntry.hostingChain: Chain? get() = chainId.takeIf { it.hostsTokens }

/** The deployment's protocol, or that it is the network's own coin. */
internal val TokenDeploymentEntry.standardLabel: String
    get() = tokenStandard?.displayName ?: AppLocalization.string("Native")

/** The letters a badge without artwork shows. */
internal val KnownToken.fallbackMark: String get() = symbol.trim().take(2).uppercase()

/** The token's own colour, or its network's for one the user added, or the theme colour. */
internal val KnownToken.badgeTint: Color
    @Composable get() = color?.color
        ?: deployments.firstOrNull()?.chainId?.entry?.color?.color
        ?: MaterialTheme.colorScheme.primary

/** One token in the known-token list: badge, name, and where it is. */
@Composable
internal fun KnownTokenRow(token: KnownToken, modifier: Modifier = Modifier) {
    val places = if (token.deployments.size == 1) {
        AppLocalization.format("dashboard.asset.onChain", token.deployments[0].chainId.displayName)
    } else {
        AppLocalization.format("knownTokens.onChains", token.deployments.size.toString())
    }
    Row(
        modifier = modifier.spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        CoinBadge(token.artworkName, token.fallbackMark, token.badgeTint, size = 36.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(token.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${token.symbol} · $places",
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!token.isBuiltIn) SourceLabel(isBuiltIn = false)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One network a token lives on: chain and standard, then precision and identifier. */
@Composable
internal fun TokenRegistryNetworkRow(entry: TokenDeploymentEntry) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = SpectraLayout.Space.xs),
        verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
            Text(
                entry.chainId.displayName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            Text(
                entry.standardLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape)
                    .padding(horizontal = SpectraLayout.Space.s, vertical = SpectraLayout.Space.xxs),
            )
        }
        Row {
            Text(AppLocalization.string("Supported Decimals"), style = MaterialTheme.typography.bodySmall, color = secondaryText)
            Spacer(Modifier.weight(1f))
            Text(entry.decimals.toString(), style = MaterialTheme.typography.bodySmall, color = secondaryText)
        }
        if (entry.contract.isNotEmpty()) {
            val label = AppLocalization.string("Token Identifier")
            SelectionContainer {
                Text(
                    breakableAnywhere(entry.contract),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { contentDescription = label },
                )
            }
        }
    }
}
