package org.dr460nf1r3.dragoneye.core.auth.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException

class LocalHostsTest {
    @Test
    fun `an address of the private, the shared, the link-local and the unique local networks is local`() =
        runTest {
            val local =
                listOf(
                    "10.0.0.1",
                    "172.16.0.1",
                    "172.31.255.255",
                    "192.168.1.5",
                    "169.254.0.1",
                    "100.64.0.1",
                    "100.127.0.1",
                    "[fe80::1]",
                    "[fe80::1%25wlan0]",
                    "febf::1",
                    "fc00::1",
                    "[fdff::1]",
                )
            val other =
                listOf(
                    "127.0.0.1",
                    "[::1]",
                    "172.32.0.1",
                    "192.169.0.1",
                    "100.63.0.1",
                    "100.128.0.1",
                    "203.0.113.1",
                    "[2001:db8::1]",
                    "fe00::1",
                )

            assertEquals(local, (local + other).filter { it in LocalHosts() })
        }

    @Test
    fun `a name is local when one of its addresses is`() =
        runTest {
            val names = mapOf("nas" to listOf("203.0.113.1", "fd00::1"), "grafana.example.org" to listOf("203.0.113.1"))
            val hosts = LocalHosts { name -> names.getValue(name).map(InetAddress::getByName) }

            assertEquals(listOf("nas"), names.keys.filter { it in hosts })
        }

    @Test
    fun `a name of the local network needs no address`() =
        runTest {
            val hosts = LocalHosts { name -> throw UnknownHostException(name) }
            val names = listOf("nas.local", "NAS.Local", "nas.local.", "local.example.org", "grafana.example.org")

            assertEquals(names.take(3), names.filter { it in hosts })
        }
}
