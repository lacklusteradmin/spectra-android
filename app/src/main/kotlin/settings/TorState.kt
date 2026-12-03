package com.precipite.spectra.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.precipite.spectra.app.WalletServiceBridge
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import uniffi.spectra_core.TorStatus

/**
 * Live Tor bootstrap and connection state, as core's refresh engine reports
 * it. Whether Tor runs follows core's committed settings; this only asks for
 * a reconnect.
 */
class TorState(private val bridge: WalletServiceBridge, private val scope: CoroutineScope) {
    var status by mutableStateOf<TorStatus>(TorStatus.Stopped)
        private set

    /** How many statuses the refresh observer has delivered. */
    private var adopted = 0L

    /** The refresh observer's writer. */
    fun adopt(status: TorStatus) {
        adopted += 1
        this.status = status
    }

    /**
     * Ask core to reconnect. Its answer is the status when it was asked; one
     * the refresh observer delivers meanwhile is newer and is kept.
     */
    fun reconnect() {
        val asked = adopted
        scope.launch {
            val answer = try {
                bridge.ready().reconnectTor()
            } catch (error: Exception) {
                TorStatus.Error(userErrorMessage(error))
            }
            if (adopted == asked) status = answer
        }
    }
}
