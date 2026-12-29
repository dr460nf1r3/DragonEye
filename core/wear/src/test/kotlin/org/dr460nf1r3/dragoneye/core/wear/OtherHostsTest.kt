package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A name that only looks like the server says where the problem is. */
class OtherHostsTest {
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
