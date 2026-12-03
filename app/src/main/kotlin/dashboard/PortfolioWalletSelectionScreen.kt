package com.precipite.spectra.dashboard

import androidx.compose.runtime.Composable
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraRowSection
import com.precipite.spectra.components.SpectraSwitchRow
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.chainName

/** Which wallets count in Home's total and its asset list. */
@Composable
internal fun PortfolioWalletSelectionScreen() {
    val app = LocalAppState.current
    SpectraPage(title = AppLocalization.string("Portfolio Wallets")) {
        SpectraRowSection(
            title = AppLocalization.string("Included In Portfolio Total"),
            footer = AppLocalization.string(
                "Only selected wallets contribute to the portfolio total and the aggregated asset list on the home page.",
            ),
            dividerInset = SpectraLayout.rowHorizontal,
        ) {
            app.wallets.forEach { wallet ->
                row {
                    SpectraSwitchRow(
                        title = wallet.name,
                        subtitle = wallet.chainName,
                        // Core's answer, not this switch's: the row shows what
                        // core committed once the command lands.
                        checked = app.wallet(wallet.id)?.includeInPortfolioTotal ?: true,
                        onCheckedChange = { app.setPortfolioInclusion(it, wallet.id) },
                    )
                }
            }
        }
    }
}
