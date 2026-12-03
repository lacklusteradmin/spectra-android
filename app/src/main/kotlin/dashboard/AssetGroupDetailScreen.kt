package com.precipite.spectra.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.AppState
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Routes
import com.precipite.spectra.app.performUserInitiatedRefresh
import com.precipite.spectra.components.BalanceText
import com.precipite.spectra.components.BadgeKind
import com.precipite.spectra.components.CoinBadge
import com.precipite.spectra.components.SpectraCard
import com.precipite.spectra.components.SpectraColors
import com.precipite.spectra.components.SpectraDetailCard
import com.precipite.spectra.components.SpectraDivider
import com.precipite.spectra.components.SpectraEmptyStateCard
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.ChainBadge
import com.precipite.spectra.models.chainName
import com.precipite.spectra.models.color
import com.precipite.spectra.models.family
import com.precipite.spectra.models.familyName
import com.precipite.spectra.models.nativeChainBadge
import com.precipite.spectra.models.standardLabel
import com.precipite.spectra.receive.beginReceive
import com.precipite.spectra.send.beginSend
import com.precipite.spectra.wallets.tools.ToolRead
import uniffi.spectra_core.AssetHolding
import uniffi.spectra_core.DashboardAssetGroup
import uniffi.spectra_core.TokenStandard

/**
 * One asset across every wallet: what it is worth, where and by whom it is
 * held, and how to move it. Read from core's current groups by id, so a
 * refresh lands here as it lands on Home.
 */
@Composable
internal fun AssetGroupDetailScreen(assetGroupId: String) {
    val app = LocalAppState.current
    val assetGroup = app.dashboardAssetGroups.firstOrNull { it.id == assetGroupId }
    val navigator = LocalNavigator.current
    SpectraPage(
        title = assetGroup?.symbol ?: "",
        onRefresh = { app.performUserInitiatedRefresh() },
        actions = {
            // Known Tokens' page for the token: what it is, and every
            // network it is on.
            if (app.tokenPreferences.tokens.any { it.tokenId == assetGroupId }) {
                IconButton(onClick = { navigator.push(Routes.TokenDetail(assetGroupId)) }) {
                    Icon(Icons.Outlined.Info, contentDescription = AppLocalization.string("Token Details"))
                }
            }
        },
    ) {
        if (assetGroup != null) {
            AssetDetailHeroCard(app, assetGroup)
            AssetMoveButtons(app, assetGroup)
            assetGroup.holdings.filter { it.coin.tokenStandard == TokenStandard.CIP113 }.forEach {
                AssetIssuerControlsCard(app, it.coin)
            }
            AssetChainBreakdownCard(app, assetGroup)
            AssetWalletBreakdownCard(app, assetGroup)
        } else {
            SpectraEmptyStateCard(
                title = AppLocalization.string("Asset not listed"),
                message = AppLocalization.string("This asset is no longer in your portfolio."),
                icon = Icons.Outlined.PieChart,
            )
        }
    }
}

/**
 * Send and Receive for this asset, from the wallets that can: Send opens on
 * a wallet holding it, Receive on the address of the one wallet on a network
 * it lives on, or on the wallet list when several are.
 */
@Composable
private fun AssetMoveButtons(app: AppState, assetGroup: DashboardAssetGroup) {
    val holdingKeys = assetGroup.holdings.map { it.coin.id }.toSet()
    val sendTarget = app.walletDerivedCache.sendEnabledWallets.firstNotNullOfOrNull { wallet ->
        app.availableSendCoins(wallet.id).firstOrNull { it.id in holdingKeys }?.let { coin -> wallet.id to coin.id }
    }
    val chains = assetGroup.holdings.map { it.coin.chainId }.toSet()
    val receiveWalletIds = app.walletDerivedCache.receiveEnabledWallets.filter { it.chainId in chains }.map { it.id }
    MoveButtons(
        canSend = sendTarget != null,
        canReceive = receiveWalletIds.isNotEmpty(),
        onSend = { sendTarget?.let { (walletId, holdingKey) -> app.beginSend(walletId = walletId, holdingKey = holdingKey) } },
        onReceive = { app.beginReceive(walletId = receiveWalletIds.singleOrNull()) },
    )
}

@Composable
private fun AssetDetailHeroCard(app: AppState, assetGroup: DashboardAssetGroup) {
    val hidden = app.preferences.hideBalances
    val amounts = app.amounts
    SpectraCard(elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(SpectraLayout.Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
        ) {
            CoinBadge(
                artworkName = assetGroup.artworkName,
                fallbackText = assetGroup.symbol,
                color = assetGroup.color,
                size = 60.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs)) {
                Text(assetGroup.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                BalanceText(
                    amounts.formattedFiat(assetGroup.totalValue),
                    isHidden = hidden,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                BalanceText(
                    amounts.formattedAssetAmount(assetGroup.totalAmount, assetGroup.symbol, assetGroup.identity.id),
                    isHidden = hidden,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = secondaryText,
                )
                Text(
                    AppLocalization.format(
                        "dashboard.asset.price",
                        amounts.formattedFiat(assetGroup.price),
                        assetGroup.symbol,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryText,
                )
            }
        }
    }
}

/**
 * What a CIP-113 token's issuer can do with it on one network, read from
 * that network's registry when the page opens.
 */
@Composable
private fun AssetIssuerControlsCard(app: AppState, holding: AssetHolding) {
    val terms = remember(holding.id) { ToolRead<List<String>>() }
    LaunchedEffect(holding.id) {
        val contract = holding.contractAddress ?: return@LaunchedEffect
        terms.load { app.bridge.ready().cip113TokenTerms(holding.chainId, contract) }
    }
    SpectraDetailCard {
        Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(AppLocalization.string("Issuer Controls"), style = MaterialTheme.typography.titleMedium)
            Text(holding.chainName, style = MaterialTheme.typography.labelSmall, color = secondaryText)
        }
        val value = terms.value
        val error = terms.error
        when {
            value != null -> value.forEach { Text(AppLocalization.string(it), style = MaterialTheme.typography.bodyMedium) }
            error != null -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
            ) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = SpectraColors.semantic.failure, modifier = Modifier.size(20.dp))
                Text(error, style = MaterialTheme.typography.bodyMedium, color = SpectraColors.semantic.failure)
            }
            else -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
            }
        }
    }
}

/**
 * Every place the asset is held, largest first.
 *
 * The badge is the **chain's**, which is what the row is about: USDC on
 * Ethereum and USDC on Solana must not look alike. The asset's colour stands
 * in for a chain the registry has no artwork for.
 */
@Composable
private fun AssetChainBreakdownCard(app: AppState, assetGroup: DashboardAssetGroup) {
    val amounts = app.amounts
    AssetBreakdownCard(AppLocalization.string("Chain Breakdown"), assetGroup.holdings) { holding ->
        val coin = holding.coin
        val badge = nativeChainBadge(coin.chainId)
        AssetBreakdownRow(
            badgeArtworkName = badge?.artworkName,
            badgeColor = badge?.color ?: coin.color,
            badgeMark = coin.chainName,
            title = coin.chainName,
            subtitle = coin.standardLabel,
            amountText = amounts.formattedAssetAmount(coin.amount, coin.symbol, coin.id),
            valueText = amounts.formattedFiat(holding.value),
            hidesBalance = app.preferences.hideBalances,
        )
    }
}

/**
 * Every wallet that holds the asset, largest first, each summed over the
 * networks it holds it on. The badge is the wallet's, as in the wallet list.
 */
@Composable
private fun AssetWalletBreakdownCard(app: AppState, assetGroup: DashboardAssetGroup) {
    val amounts = app.amounts
    val shares = assetGroup.wallets.mapNotNull { share -> app.wallet(share.walletId)?.let { share to it } }
    AssetBreakdownCard(AppLocalization.string("Wallet Breakdown"), shares) { (share, wallet) ->
        val badge = nativeChainBadge(wallet.family)
        AssetBreakdownRow(
            badgeArtworkName = badge?.artworkName,
            badgeColor = badge?.color ?: ChainBadge.FALLBACK.color,
            badgeMark = wallet.familyName,
            title = wallet.name,
            subtitle = wallet.chainName,
            amountText = amounts.formattedAssetAmount(share.amount, assetGroup.symbol, assetGroup.identity.id),
            valueText = amounts.formattedFiat(share.value),
            hidesBalance = app.preferences.hideBalances,
        )
    }
}

/** A titled card of breakdown rows with dividers between them. */
@Composable
private fun <T> AssetBreakdownCard(title: String, items: List<T>, row: @Composable (T) -> Unit) {
    SpectraDetailCard(title = title) {
        items.forEachIndexed { index, item ->
            row(item)
            if (index < items.lastIndex) SpectraDivider()
        }
    }
}

/** One share of the asset: where or who, then how much and what it is worth. */
@Composable
private fun AssetBreakdownRow(
    badgeArtworkName: String?,
    badgeColor: Color,
    badgeMark: String,
    title: String,
    subtitle: String,
    amountText: String,
    valueText: String,
    hidesBalance: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        CoinBadge(artworkName = badgeArtworkName, fallbackText = badgeMark, color = badgeColor, size = 30.dp, kind = BadgeKind.CHAIN)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = secondaryText)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            BalanceText(
                amountText,
                isHidden = hidesBalance,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            BalanceText(valueText, isHidden = hidesBalance, style = MaterialTheme.typography.bodySmall, color = secondaryText, maxLines = 1)
        }
    }
}
