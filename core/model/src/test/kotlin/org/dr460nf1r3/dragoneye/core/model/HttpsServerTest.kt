package org.dr460nf1r3.dragoneye.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class HttpsServerTest {
    @Test
    fun `finds the host and the port that get a credential`() {
        val addresses = listOf("https://grafana.example.org/base", "HTTPS://Grafana.Example.org:8443", "https://[::1]")

        assertEquals(
            listOf(
                HttpsServer(host = "grafana.example.org", port = 443),
                HttpsServer(host = "grafana.example.org", port = 8443),
                HttpsServer(host = "[::1]", port = 443),
            ),
            addresses.map(HttpsServer::parse),
        )
    }

    @Test
    fun `refuses what is not only the address of an HTTPS server`() {
        val others =
            listOf(
                "http://grafana.example.org",
                "grafana.example.org",
                "https://",
                "https://dragon@grafana.example.org",
                "https://grafana.example.org?org=1",
                "https://grafana.example.org#top",
                "https://grafana example",
                "",
            )

        assertEquals(others.map { null }, others.map(HttpsServer::parse))
    }
}
