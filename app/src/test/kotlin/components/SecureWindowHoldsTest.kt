package com.precipite.spectra.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A window stays secure until the last page that asked for it leaves, in any order. */
class SecureWindowHoldsTest {
    @Test
    fun theLastReleaseClearsWhicheverPageLeavesFirst() {
        val window = Any()
        val other = Any()
        assertTrue(SecureWindowHolds.hold(window))
        // The arriving page of a transition holds while the leaving one still does.
        assertFalse(SecureWindowHolds.hold(window))
        assertTrue(SecureWindowHolds.hold(other))
        assertFalse(SecureWindowHolds.release(window))
        assertTrue(SecureWindowHolds.release(window))
        assertFalse(SecureWindowHolds.release(window))
        assertTrue(SecureWindowHolds.release(other))
    }
}
