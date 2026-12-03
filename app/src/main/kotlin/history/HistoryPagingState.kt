package com.precipite.spectra.history

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Paging through on-chain history: which wallets core says have pages left,
 * which failed to read it, which its network's nodes cut short, and whether a
 * page is being fetched. Core owns the cursors and the stored history; this
 * holds what the history screen's "Load more" button, its read failure and
 * its note on where history starts read.
 */
class HistoryPagingState {
    /** Wallets whose chain history has pages left, from core's transaction snapshot. */
    var walletsWithMoreHistory by mutableStateOf(emptySet<String>())
        private set
    /** Wallets whose last history read failed, from the same snapshot. */
    var walletsWithFailedHistory by mutableStateOf(emptySet<String>())
        private set
    /**
     * Wallets whose network's nodes no longer keep some of their older history,
     * with the Unix seconds what they keep starts at, from the same snapshot.
     */
    var historyKeptSince by mutableStateOf(emptyMap<String, Double>())
        private set
    var isLoadingMore by mutableStateOf(false)
        private set

    /** The only writer of what core says, called with each transaction snapshot. */
    fun adopt(
        walletsWithMoreHistory: Set<String>,
        walletsWithFailedHistory: Set<String>,
        historyKeptSince: Map<String, Double>,
    ) {
        if (this.walletsWithMoreHistory != walletsWithMoreHistory) this.walletsWithMoreHistory = walletsWithMoreHistory
        if (this.walletsWithFailedHistory != walletsWithFailedHistory) this.walletsWithFailedHistory = walletsWithFailedHistory
        if (this.historyKeptSince != historyKeptSince) this.historyKeptSince = historyKeptSince
    }

    fun canLoadMore(walletIds: Set<String>): Boolean =
        !isLoadingMore && walletIds.any { it in walletsWithMoreHistory }

    fun hasFailedHistory(walletIds: Set<String>): Boolean = walletIds.any { it in walletsWithFailedHistory }

    /** The latest Unix seconds before which some of [walletIds]' history is not kept, or null when all of it is. */
    fun historyKeptSince(walletIds: Set<String>): Double? = walletIds.mapNotNull { historyKeptSince[it] }.maxOrNull()

    /** Fetch the next page for [walletIds] through [fetch], one fetch at a time. */
    suspend fun loadMore(walletIds: Set<String>, fetch: suspend (Set<String>) -> Unit) {
        if (isLoadingMore || walletIds.isEmpty()) return
        isLoadingMore = true
        try {
            fetch(walletIds)
        } finally {
            isLoadingMore = false
        }
    }
}
