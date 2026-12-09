package com.precipite.spectra.send

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uniffi.spectra_core.CoinHold
import uniffi.spectra_core.CoinOutpoint
import uniffi.spectra_core.SendPayment
import uniffi.spectra_core.UnspentOutput
import uniffi.spectra_core.UtxoSendOptions

/** A Bitcoin send's options go to core as typed, and only when something is asked. */
class UtxoSendOptionsTest {
    private val coin = CoinOutpoint(txid = "ab".repeat(32), vout = 1u)

    // A decimal field as a device with a comma separator reads it: android.icu
    // is not on the JVM test classpath.
    private val readDecimal = { text: String -> text.trim().replace(',', '.') }

    private fun options(feeRate: String, coins: List<CoinOutpoint>, payments: List<SendPayment>) =
        utxoSendOptions(feeRate, coins, payments, readDecimal)

    @Test
    fun nothingAskedIsNoOptions() {
        assertNull(options("", emptyList(), emptyList()))
        assertNull(options("  ", emptyList(), listOf(SendPayment(address = " ", amount = ""))))
    }

    @Test
    fun aBlankRateIsTheNetworksRate() {
        assertEquals(
            UtxoSendOptions(feeRate = null, coins = listOf(coin), additionalPayments = emptyList()),
            options(" ", listOf(coin), emptyList()),
        )
    }

    @Test
    fun aRateAndAnAmountAreReadAsDecimalFields() {
        assertEquals(
            UtxoSendOptions(
                feeRate = "2.5",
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
