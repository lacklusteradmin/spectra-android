package com.precipite.spectra.wallets.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Dapps page opens https pages only; a bare host is taken as one. */
class DappAddressTest {
    @Test
    fun aBareHostOpensOverHttps() {
        assertEquals("https://app.example.org", dappAddress("app.example.org"))
        assertEquals("https://app.example.org:8443/swap?pair=ada", dappAddress("  app.example.org:8443/swap?pair=ada "))
    }

    @Test
    fun anHttpsAddressOpensAsTyped() {
        assertEquals("https://app.example.org/", dappAddress("https://app.example.org/"))
        assertEquals("HTTPS://app.example.org", dappAddress("HTTPS://app.example.org"))
    }

    @Test
    fun everyOtherSchemeIsRefused() {
        assertNull(dappAddress("http://app.example.org"))
        assertNull(dappAddress("file:///sdcard/page.html"))
        assertNull(dappAddress("javascript:alert(1)"))
        assertNull(dappAddress("data:text/html,<p>"))
    }

    @Test
    fun anAddressWithoutAHostIsRefused() {
        assertNull(dappAddress(""))
        assertNull(dappAddress("   "))
        assertNull(dappAddress("https://"))
        assertNull(dappAddress("app example org"))
    }
}
