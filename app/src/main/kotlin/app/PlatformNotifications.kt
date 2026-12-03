package com.precipite.spectra.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.precipite.spectra.R
import com.precipite.spectra.components.HIDDEN_BALANCE_MASK
import com.precipite.spectra.components.shortAddress
import com.precipite.spectra.diagnostics.WalletDiagnosticsState
import com.precipite.spectra.models.AmountPresentation
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.chainName
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.formatPercent
import com.precipite.spectra.models.sendOutcomeDetail
import kotlinx.coroutines.CancellationException
import uniffi.spectra_core.AppSettings
import uniffi.spectra_core.LargeMovementEvaluation
import uniffi.spectra_core.PriceAlertCondition
import uniffi.spectra_core.PriceAlertNotification
import uniffi.spectra_core.TransactionRecord
import uniffi.spectra_core.TransactionStatus
import uniffi.spectra_core.TransactionStatusChange

/**
 * What this platform has for telling the user something: a notification.
 *
 * Core decides what is worth telling the user — a price alert, a large
 * portfolio movement, a send reaching a terminal status — and logs it. A
 * send waiting on its chain has an ongoing notification, as iOS has a Live
 * Activity. No view reads anything here, so nothing is kept: the system holds
 * the posted notifications, and gives them back after a relaunch. While Hide
 * Balances is on, none shows how much the user holds or sent.
 */
class PlatformNotifications(
    context: Context,
    private val bridge: WalletServiceBridge,
    private val diagnostics: WalletDiagnosticsState,
    /** Hide Balances, read as each notification is posted. */
    private val preferences: AppUserPreferences,
) {
    private val context = context.applicationContext

    init {
        val manager = this.context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_TRANSACTIONS, AppLocalization.string("Transactions"), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CHANNEL_ALERTS, AppLocalization.string("Price Alerts"), NotificationManager.IMPORTANCE_DEFAULT),
                // Quiet: the row is there to look at, and the outcome is its own notification.
                NotificationChannel(CHANNEL_SENDS, AppLocalization.string("Sending"), NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    /**
     * Asks once; after the first answer the system replies without asking.
     * Nothing waits on the answer: whether a notification shows is the
     * system's to decide.
     */
    fun requestPermission() {
        if (hasPermission()) return
        val activity = CurrentActivity.get() ?: return
        ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_CODE)
    }

    /** A send asks only when an alert that needs the permission is on. */
    fun requestPermissionAfterSend(settings: AppSettings) {
        if (settings.useTransactionStatusNotifications || settings.useLargeMovementNotifications) requestPermission()
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun builder(channel: String, title: String, body: String): NotificationCompat.Builder {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
    }

    private fun post(identifier: String, channel: String, title: String, body: String) {
        notify(identifier, builder(channel, title, body).build())
    }

    private fun notify(identifier: String, notification: Notification) {
        if (!hasPermission()) return
        try {
            NotificationManagerCompat.from(context).notify(identifier, 0, notification)
        } catch (error: SecurityException) {
            diagnostics.appendOperationalLog(category = "Notifications", message = error.message ?: "SecurityException")
        }
    }

    fun deliverPriceAlerts(notifications: List<PriceAlertNotification>, amounts: AmountPresentation) {
        notifications.forEach { postPriceAlert(it, amounts) }
    }

    /** One sentence per condition, so each language words both directions. */
    private fun postPriceAlert(notification: PriceAlertNotification, amounts: AmountPresentation) {
        val template = when (notification.condition) {
            PriceAlertCondition.ABOVE -> "%@ on %@ is now %@, above your target of %@."
            PriceAlertCondition.BELOW -> "%@ on %@ is now %@, below your target of %@."
        }
        post(
            identifier = "price-alert-${notification.id}-${System.nanoTime()}",
            channel = CHANNEL_ALERTS,
            title = AppLocalization.format("%@ price alert", notification.symbol),
            body = AppLocalization.format(
                template,
                notification.assetDisplayName,
                notification.chainId.displayName,
                amounts.formattedFiat(notification.livePrice, notification.currency),
                amounts.formattedFiat(notification.targetPrice, notification.currency),
            ),
        )
    }

    /** The change in value, and its share of the portfolio; the share alone while balances are hidden. */
    fun deliverPortfolioMovement(evaluation: LargeMovementEvaluation, amounts: AmountPresentation) {
        val percent = formatPercent(evaluation.ratio)
        val body = if (preferences.hideBalances) {
            AppLocalization.format(
                if (evaluation.directionUp) {
                    "Your portfolio rose by %@ since the last sync."
                } else {
                    "Your portfolio fell by %@ since the last sync."
                },
                percent,
            )
        } else {
            AppLocalization.format(
                if (evaluation.directionUp) {
                    "Your portfolio rose by %@ (%@) since the last sync."
                } else {
                    "Your portfolio fell by %@ (%@) since the last sync."
                },
                amounts.formattedFiat(evaluation.absoluteDelta, evaluation.currency),
                percent,
            )
        }
        post(
            identifier = "portfolio-movement-${System.nanoTime()}",
            channel = CHANNEL_ALERTS,
            title = AppLocalization.string("Large portfolio movement detected"),
            body = body,
        )
    }

    /**
     * Each status change ends the send's ongoing notification, and those core
     * says are worth one are told in a notification of their own.
     */
    suspend fun deliverPendingStatusChanges(changes: List<TransactionStatusChange>, amounts: AmountPresentation) {
        for (change in changes) {
            if (!change.statusChanged) continue
            val transaction = runCatching { bridge.ready().transaction(change.id) }.getOrNull() ?: continue
            finishSendProgress(transaction, change.newStatus, amounts, toldElsewhere = change.notify)
            if (change.notify) postTransactionStatus(transaction, change.newStatus)
        }
    }

    // ── A send waiting on its chain ──────────────────────────────────────

    private fun sendProgressTag(transactionId: String) = "send-progress-$transactionId"

    /**
     * The transactions whose ongoing notification the system still shows; a
     * row already showing its outcome is not one.
     */
    private fun shownSendProgress(): Set<String> =
        context.getSystemService(NotificationManager::class.java)?.activeNotifications.orEmpty()
            .filter { it.notification.flags and Notification.FLAG_ONGOING_EVENT != 0 }
            .mapNotNull { it.tag?.removePrefix("send-progress-")?.takeIf { id -> id != it.tag } }
            .toSet()

    private fun sendProgressBuilder(transaction: TransactionRecord, title: String, body: String, amounts: AmountPresentation) =
        builder(CHANNEL_SENDS, title, body)
            .setSubText(
                if (preferences.hideBalances) {
                    "$HIDDEN_BALANCE_MASK ${transaction.symbol}"
                } else {
                    amounts.formattedAssetAmount(transaction.amount, transaction.symbol, transaction.deploymentId)
                },
            )
            .setContentInfo(shortAddress(transaction.address))
            .setWhen((transaction.createdAtUnix * 1000).toLong())
            .setShowWhen(true)

    /**
     * A broadcast was accepted and the transaction is waiting on the chain:
     * an ongoing row with the send's amount and destination, which the system
     * clears after an hour if no status arrives, as a Live Activity goes stale.
     */
    fun startSendProgress(transaction: TransactionRecord, amounts: AmountPresentation) {
        if (!transaction.submitted || transaction.status != TransactionStatus.PENDING) return
        val tag = sendProgressTag(transaction.id)
        val notification = sendProgressBuilder(
            transaction,
            title = AppLocalization.string("Sending"),
            body = AppLocalization.format("Waiting for %@ to confirm this send.", transaction.chainName),
            amounts = amounts,
        )
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setProgress(0, 0, true)
            .setTimeoutAfter(SEND_PROGRESS_STALE_AFTER_MILLIS)
            .build()
        notify(tag, notification)
    }

    /**
     * Core reported a terminal status. The ongoing row goes; where no
     * notification of its own tells the outcome, the row shows it for five
     * minutes, as a finished Live Activity lingers.
     */
    private fun finishSendProgress(
        transaction: TransactionRecord,
        newStatus: TransactionStatus,
        amounts: AmountPresentation,
        toldElsewhere: Boolean,
    ) {
        val tag = sendProgressTag(transaction.id)
        if (transaction.id !in shownSendProgress()) return
        val title = when (newStatus) {
            TransactionStatus.CONFIRMED -> AppLocalization.string("Sent")
            TransactionStatus.FAILED -> AppLocalization.string("Send failed")
            TransactionStatus.PENDING -> return
        }
        val body = transaction.sendOutcomeDetail(newStatus)
        if (toldElsewhere || body == null) {
            NotificationManagerCompat.from(context).cancel(tag, 0)
            return
        }
        notify(tag, sendProgressBuilder(transaction, title, body, amounts).setTimeoutAfter(SEND_OUTCOME_LINGER_MILLIS).build())
    }

    /**
     * Settle the rows whose transaction stopped being in flight while the app
     * was not running to see it. A read failure keeps the row for the next
     * try; a record that is gone takes its row with it.
     */
    suspend fun reconcileSendProgress(amounts: AmountPresentation) {
        for (id in shownSendProgress()) {
            val transaction = try {
                bridge.ready().transaction(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                diagnostics.appendOperationalLog(category = "Notifications", message = error.toString())
                continue
            }
            when {
                transaction == null -> NotificationManagerCompat.from(context).cancel(sendProgressTag(id), 0)
                transaction.status != TransactionStatus.PENDING ->
                    finishSendProgress(transaction, transaction.status, amounts, toldElsewhere = false)
            }
        }
    }

    private fun postTransactionStatus(transaction: TransactionRecord, newStatus: TransactionStatus) {
        val body = transaction.sendOutcomeDetail(newStatus) ?: return
        val title = if (newStatus == TransactionStatus.CONFIRMED) {
            AppLocalization.format("%@ transaction confirmed", transaction.symbol)
        } else {
            AppLocalization.format("%@ transaction failed", transaction.symbol)
        }
        post("transaction-status-${transaction.id}-$newStatus", CHANNEL_TRANSACTIONS, title, body)
    }

    private companion object {
        const val CHANNEL_TRANSACTIONS = "transactions"
        const val CHANNEL_ALERTS = "alerts"
        const val CHANNEL_SENDS = "sends"
        const val REQUEST_CODE = 41
        const val SEND_PROGRESS_STALE_AFTER_MILLIS = 60 * 60 * 1000L
        const val SEND_OUTCOME_LINGER_MILLIS = 5 * 60 * 1000L
    }
}
