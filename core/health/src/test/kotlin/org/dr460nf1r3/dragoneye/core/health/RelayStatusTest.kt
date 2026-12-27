package org.dr460nf1r3.dragoneye.core.health

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** The app and the relay can have different versions, so the text must not change. */
class RelayStatusTest {
    @Test
    fun `writes only what the relay knows`() {
        val status = RelayStatus(version = "0.3.0", startedAt = Instant.ofEpochSecond(1))

        assertEquals("""{"version":"0.3.0","startedAt":"1970-01-01T00:00:01Z"}""", Json.encodeToString(status))
    }

    @Test
    fun `reads all properties`() {
        val text =
            """{"version":"0.4.0","startedAt":"1970-01-01T00:00:01Z",""" +
                """"lastWebhookAt":"1970-01-01T00:00:02Z","devices":2,"failingTasks":["cleanup"]}"""

        val expected =
            RelayStatus(
                version = "0.4.0",
                startedAt = Instant.ofEpochSecond(1),
                lastWebhookAt = Instant.ofEpochSecond(2),
                devices = 2,
                failingTasks = listOf("cleanup"),
            )
        assertEquals(expected, Json.decodeFromString<RelayStatus>(text))
        assertEquals(text, Json.encodeToString(expected))
    }
}
