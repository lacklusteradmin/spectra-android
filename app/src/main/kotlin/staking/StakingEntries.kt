package com.precipite.spectra.staking

import androidx.navigation3.runtime.EntryProviderScope
import com.precipite.spectra.app.Route
import com.precipite.spectra.app.Routes
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.wallets.tools.WithWallet

/**
 * A wallet's staking page. Its validator list is drawn in its place and its
 * confirmations over it, not pushed: the page holds the staking form.
 */
fun EntryProviderScope<Route>.stakingEntries() {
    entry<Routes.WalletStaking> { route ->
        WithWallet(route.walletId, AppLocalization.string("Staking")) { WalletStakingView(it) }
    }
}
