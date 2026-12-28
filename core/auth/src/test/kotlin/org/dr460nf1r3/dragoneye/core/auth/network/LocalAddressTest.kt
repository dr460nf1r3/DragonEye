package org.dr460nf1r3.dragoneye.core.auth.network

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalAddressTest {
    /** A name that looks like an address is also a name, and a lookup of it would need the network. */
    @Test
    fun `an address of the local network or of the phone is local, and a name is not`() {
        val local =
            listOf(
                "10.0.0.1",
                "192.168.1.5:8443",
                "127.0.0.1",
                "0.0.0.0:8080",
                "169.254.0.1",
                "[::1]:8443",
                "[fd00::1]",
                "[fe80::1]",
            )
        val other =
            listOf(
                "203.0.113.1",
                "[2001:db8::1]:8443",
                "nas.local",
                "localhost:8443",
                "192.168.1.5.example.org",
                "192.168.1.500",
                "192.168.1",
                "",
            )

        assertEquals(local, (local + other).filter(::isLocalAddress))
    }
}
