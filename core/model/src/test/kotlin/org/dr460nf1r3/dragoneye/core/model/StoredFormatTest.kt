package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** The app keeps these types in files. A changed name makes the file of an older version unreadable. */
class StoredFormatTest {
    @Test
    fun `reads a stored profile`() {
        val stored =
            """
            {
              "id": "a1", "name": "Home", "issuer": "https://auth.example.org", "clientId": "dragoneye",
              "grafanaUrl": "https://grafana.example.org", "prometheusUid": "prometheus",
              "alertmanagerUid": "alertmanager", "relayUrl": null, "areUserCertificatesTrusted": true
            }
            """.trimIndent()

        val profile =
            Profile(
                id = ProfileId("a1"),
                name = "Home",
                issuer = "https://auth.example.org",
                clientId = "dragoneye",
                grafanaUrl = "https://grafana.example.org",
                prometheusUid = "prometheus",
                alertmanagerUid = "alertmanager",
                relayUrl = null,
                areUserCertificatesTrusted = true,
            )

        assertEquals(profile, Json.decodeFromString<Profile>(stored))
    }

    @Test
    fun `keeps the milliseconds of a time range`() {
        val start = Instant.parse("2026-12-26T12:00:00.125Z")
        val range = TimeRange(start = start, end = start.plusMillis(1))

        val stored = Json.encodeToString(range)

        assertEquals("""{"start":"2026-12-26T12:00:00.125Z","end":"2026-12-26T12:00:00.126Z"}""", stored)
        assertEquals(range, Json.decodeFromString<TimeRange>(stored))
    }
}
