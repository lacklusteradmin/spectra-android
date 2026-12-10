package com.precipite.spectra.send

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.spectra_core.CoinHold
import uniffi.spectra_core.CoinOutpoint
import uniffi.spectra_core.FeePriority
import uniffi.spectra_core.SendOptions
import uniffi.spectra_core.SendOptionsOffered
import uniffi.spectra_core.SendPayment
import uniffi.spectra_core.UnspentOutput

/** A send's options go to core as typed, only where its network offers them, and only when something is asked. */
class SendOptionsTest {
    private val coin = CoinOutpoint(txid = "ab".repeat(32), vout = 1u)
    private val bitcoin = SendOptionsOffered(feeRate = true, feePriority = false, coins = true, furtherRecipients = true)
    private val monero = SendOptionsOffered(feeRate = false, feePriority = true, coins = false, furtherRecipients = true)

    // A decimal field as a device with a comma separator reads it: android.icu
    // is not on the JVM test classpath.
    private val readDecimal = { text: String -> text.trim().replace(',', '.') }

    private fun options(
        feeRate: String,
        coins: List<CoinOutpoint>,
        payments: List<SendPayment>,
        offered: SendOptionsOffered = bitcoin,
        priority: FeePriority = FeePriority.NORMAL,
    ) = sendOptions(offered, feeRate, coins, payments, priority, readDecimal)

    @Test
    fun nothingAskedIsNoOptions() {
        assertNull(options("", emptyList(), emptyList()))
        assertNull(options("  ", emptyList(), listOf(SendPayment(address = " ", amount = ""))))
        assertNull(options("", emptyList(), emptyList(), offered = monero, priority = FeePriority.NORMAL))
    }

    @Test
    fun aBlankRateIsTheNetworksRate() {
        assertEquals(
            SendOptions(feeRate = null, feePriority = null, coins = listOf(coin), additionalPayments = emptyList()),
            options(" ", listOf(coin), emptyList()),
        )
    }

    @Test
    fun aRateAndAnAmountAreReadAsDecimalFields() {
        assertEquals(
            SendOptions(
                feeRate = "2.5",
                feePriority = null,
                coins = emptyList(),
                additionalPayments = listOf(SendPayment(address = "bc1qrecipient", amount = "0.001")),
            ),
            options(" 2,5 ", emptyList(), listOf(SendPayment(address = " bc1qrecipient ", amount = "0,001"))),
        )
    }

    @Test
    fun aBlankRecipientRowIsDroppedAndAHalfTypedOneKept() {
        val read = options(
            "",
            emptyList(),
            listOf(
                SendPayment(address = "", amount = ""),
                SendPayment(address = "bc1qrecipient", amount = ""),
            ),
        )
        assertEquals(listOf(SendPayment(address = "bc1qrecipient", amount = "")), read?.additionalPayments)
    }

    /** Each option goes only where the network offers it: a Monero send carries no rate or coins, a Bitcoin one no priority. */
    @Test
    fun onlyWhatTheNetworkOffersGoes() {
        val payments = listOf(SendPayment(address = "4second", amount = "0.2"))
        assertEquals(
            SendOptions(feeRate = null, feePriority = FeePriority.FAST, coins = emptyList(), additionalPayments = payments),
            options("3", listOf(coin), payments, offered = monero, priority = FeePriority.FAST),
        )
        assertNull(options("3", listOf(coin), emptyList(), offered = monero))
        assertEquals(null, options("", emptyList(), payments, priority = FeePriority.FASTEST)?.feePriority)
        assertNull(options("3", listOf(coin), payments, offered = NO_OPTIONS, priority = FeePriority.FAST))
    }

    @Test
    fun onlyCoinsHeldBackByNothingCanBeChosen() {
        fun output(vout: UInt, hold: CoinHold?, frozen: Boolean) = UnspentOutput(
            txid = "cd".repeat(32),
            vout = vout,
            address = "bc1qowner",
            amount = "0.0001",
            confirmations = 3u,
            hold = hold,
            frozen = frozen,
        )
        val plain = output(0u, hold = null, frozen = false)
        val outputs = listOf(
            plain,
            output(1u, hold = null, frozen = true),
            output(2u, hold = CoinHold.Maturing, frozen = false),
            output(3u, hold = CoinHold.Inscribed(listOf("${"ef".repeat(32)}i0")), frozen = false),
            output(4u, hold = CoinHold.Assets, frozen = false),
            output(5u, hold = CoinHold.Unlisted, frozen = false),
        )
        assertEquals(listOf(plain), choosableCoins(outputs))
    }
}
