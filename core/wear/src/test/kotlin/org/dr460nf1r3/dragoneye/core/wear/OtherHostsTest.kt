package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** A name that only looks like the server says where the problem is. */
class OtherHostsTest {
    /** The word before and after the letters is not a part of the host. */
    @Test
    fun `the letters of the host with spaces between them are removed`() {
        val hosts = HOME.copy(login = LoginMethod.Password).hosts
        mapOf(
            "See g r a f a n a . e x a m p l e . o r g now" to "See … now",
            "See g  r a\u00A0f a n a . e x a m p l e . o r g, now" to "See … now",
            "See ( G R A F A N A . E X A M P L E . O R G ) now" to "See … now",
            "Port 3 g r a f a n a . e x a m p l e . o r g" to "Port …",
            "See grafana . example . org now" to "See … now",
        ).forEach { (text, shown) ->
            assertEquals(shown, text.cutTo(length = 100, hosts))
            assertTrue(text, hosts.areIn(text))
        }
    }

    /** The phone has two seconds for all alerts, and a summary can have any length. */
    @Test
    fun `a text of any length takes little time and ends before a host that is cut`() {
        val hosts = HOME.copy(login = LoginMethod.Password).hosts
        val blob = "aGVsbG8gd29ybGQ".repeat(10_000)
        val texts = listOf(blob, "%25".repeat(50_000), "a ".repeat(50_000), "=2525".repeat(30_000))

        val started = TimeSource.Monotonic.markNow()
        texts.forEach { it.cutTo(length = 200, hosts) }
        val duration = started.elapsedNow()

        assertTrue("$duration", duration < 2.seconds)
        (3_900..4_100).forEach { length ->
            val shown = "https://x/${"a".repeat(length)} grafana.example.org".cutTo(length = 200, hosts)
            assertFalse("$length: $shown", "gra" in shown)
        }
    }

    @Test
    fun `another host stays`() {
        listOf(
            "https://grafana.example.org" to "xgrafana.example.org",
            "https://grafana.example.org" to "grafana.example.organic",
            "https://grafana.example.org" to "100%",
            "http://10.0.0.1" to "10.0.0.12:9100",
            "http://10.0.0.1" to "ip=110.0.0.1",
            "http://[fd00::1]" to "fd00::12",
            "http://[fd00::1]" to "12:30:01",
            "http://10.0.0.1" to "10.1",
            "http://10.0.0.1" to "10.0.1",
            "http://10.0.0.1" to "167772162",
            "http://10.0.0.1" to "0x",
            "http://10.0.0.1" to "99999999999999999999999",
            "https://grafana.example.org" to "aHR0cHM6Ly9vdGhlci5leGFtcGxlLm9yZy8=",
            "https://grafana.example.org" to "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            "https://grafana.example.org" to "123e4567-e89b-12d3-a456-426614174000",
            "https://grafana.example.org" to "org.springframework.boot.autoconfigure.web.servlet.DispatcherServlet",
            "https://grafana.example.org" to "a b c d e . f",
            "https://grafana.example.org" to "at grafana . Then restart",
            "http://grafana:3000" to "grafana : 3 errors",
            "http://grafana:3000" to "Z3JhZmFuYQ==",
            "http://grafana:3000" to "g r a f a n a",
            "http://grafana:3000" to "grafana-agent",
            "http://grafana:3000" to "Grafana",
        ).forEach { (server, word) ->
            val hosts = HOME.copy(grafanaUrl = server, login = LoginMethod.Password).hosts

            assertEquals("See $word now", "See $word now".cutTo(length = 100, hosts))
        }
        val hosts = HOME.copy(grafanaUrl = "http://grafana:3000", login = LoginMethod.Password).hosts
        assertFalse(hosts.areIn("grafana-agent"))
        assertTrue("a whole label", hosts.areIn("Grafana"))
    }
}
