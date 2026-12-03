package com.precipite.spectra.history

import com.precipite.spectra.app.AppState
import com.precipite.spectra.app.DeviceAuthenticationAction
import com.precipite.spectra.app.authenticate
import com.precipite.spectra.app.refreshTransactionProjection
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.localizedTitle
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.CancellationException
import uniffi.spectra_core.TransactionStatus

/** Ask the network about [transactionId] again; what came of it, worded for the page. */
suspend fun AppState.retryUTXOTransactionStatus(transactionId: String): String = try {
    val change = bridge.ready().recheckTransactionStatus(transactionId)
    refreshTransactionProjection()
    notifications.deliverPendingStatusChanges(listOf(change), amounts)
    if (change.statusChanged) {
        AppLocalization.format("Status updated: %@.", change.newStatus.localizedTitle)
    } else {
        when (change.newStatus) {
            TransactionStatus.PENDING -> AppLocalization.string("No confirmation yet. Spectra will keep retrying automatically.")
            TransactionStatus.CONFIRMED -> AppLocalization.string("Transaction is confirmed.")
            TransactionStatus.FAILED -> AppLocalization.string("The network reports this transaction as failed.")
        }
    }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    // Core logs the failed recheck.
    diagnostics.loadFromSQLite()
    userErrorMessage(error)
}

/**
 * Send the signed [transactionId] to its network again, after the device
 * owner allows it as they would a send; what came of it, worded for the page.
 */
suspend fun AppState.rebroadcastSignedTransaction(transactionId: String): String {
    authenticate(DeviceAuthenticationAction.SEND, AppLocalization.string("Authorize transaction rebroadcast"))
        ?.let { return it }
    return try {
        val transactionHash = bridge.ready().rebroadcastTransaction(transactionId)
        refreshTransactionProjection()
        AppLocalization.format("Transaction rebroadcasted: %@. Network confirmation is pending.", transactionHash)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        userErrorMessage(error)
    }
}
