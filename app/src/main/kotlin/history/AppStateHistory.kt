package com.precipite.spectra.history

import com.precipite.spectra.app.AppState
import com.precipite.spectra.app.performCoreRefresh
import com.precipite.spectra.app.refreshTransactionProjection
import kotlinx.coroutines.CancellationException
import uniffi.spectra_core.AppRefreshIntent
import uniffi.spectra_core.Chain
import uniffi.spectra_core.HistoryRefreshScope

/** Fetch the next page of on-chain history for [walletIds], one fetch at a time. */
suspend fun AppState.loadMoreOnChainHistory(walletIds: Set<String>) {
    historyPaging.loadMore(walletIds) { ids ->
        adoptHistoryRefresh(HistoryRefreshScope.Wallets(ids.toList()), loadMore = true)
    }
}

suspend fun AppState.refreshHistory(chain: Chain) {
    adoptHistoryRefresh(HistoryRefreshScope.Chains(listOf(chain)))
}

/**
 * Run a history refresh and adopt what it changed.
 *
 * Core records the run's diagnostics rows and the chain's health itself;
 * this re-reads them.
 */
private suspend fun AppState.adoptHistoryRefresh(refreshScope: HistoryRefreshScope, loadMore: Boolean = false) {
    try {
        bridge.ready().refreshHistory(refreshScope, loadMore, null, 0.0)
        chainDiagnosticsState.diagnosticsRevision += 1
        diagnostics.loadFromSQLite()
        // A run changes which wallets have more history, or failed to read
        // it, even when it stores no record.
        refreshTransactionProjection()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        appendOperationalLog("History", error.toString())
    }
}

/** A refresh of one chain the user asked for. */
suspend fun AppState.performUserInitiatedRefresh(chain: Chain): Boolean = performCoreRefresh(AppRefreshIntent.Chain(chain))
