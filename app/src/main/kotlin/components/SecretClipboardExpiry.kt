package com.precipite.spectra.components

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Takes a copied secret off the clipboard once its minute is over.
 *
 * Only the app in the foreground may read the clipboard, but any may clear
 * it, so in the foreground a clip copied since is left alone and from the
 * background, where pasting the secret into another app leaves Spectra, the
 * clipboard is cleared whatever it holds ([secretClipboardOutlived]). The
 * minute is timed twice: on the main thread, which keeps time while Spectra
 * runs, and by an alarm, which the system delivers to a process it froze or
 * ended once Spectra left the foreground, a little after the minute if it
 * batches alarms. Whichever comes first cancels the other, so a clip copied
 * after the secret is cleared is not cleared again.
 */
class SecretClipboardExpiry : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        handler.removeCallbacksAndMessages(TOKEN)
        expire(context, intent.getLongExtra(EXTRA_STAMP, 0))
    }

    companion object {
        private const val EXTRA_STAMP = "com.precipite.spectra.secretClipboardStamp"
        private val TOKEN = Any()
        private val handler = Handler(Looper.getMainLooper())

        /** Clear the secret copied at [stamp] a minute from now. */
        fun schedule(context: Context, stamp: Long) {
            val app = context.applicationContext
            handler.removeCallbacksAndMessages(TOKEN)
            handler.postAtTime(
                {
                    app.getSystemService(AlarmManager::class.java)?.cancel(alarm(app, stamp))
                    expire(app, stamp)
                },
                TOKEN,
                SystemClock.uptimeMillis() + SECRET_CLIPBOARD_LIFETIME_MILLIS,
            )
            app.getSystemService(AlarmManager::class.java)?.set(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + SECRET_CLIPBOARD_LIFETIME_MILLIS,
                alarm(app, stamp),
            )
        }

        /** The one alarm a secret's minute is timed by; a later copy's replaces it. */
        private fun alarm(context: Context, stamp: Long): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SecretClipboardExpiry::class.java).putExtra(EXTRA_STAMP, stamp),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun expire(context: Context, stamp: Long) {
            val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
            if (secretClipboardOutlived(clipboard.primaryClipDescription, stamp)) clipboard.clearPrimaryClip()
        }
    }
}

/**
 * Whether once the minute of the secret copied at [stamp] is over the
 * clipboard is cleared: unless what it holds is readable and was copied
 * since. A clip that cannot be read ([ClipboardManager.getPrimaryClipDescription]
 * answers `null` to an app not in the foreground) may still be the secret.
 */
internal fun secretClipboardOutlived(now: ClipDescription?, stamp: Long): Boolean =
    now == null || now.timestamp == stamp
