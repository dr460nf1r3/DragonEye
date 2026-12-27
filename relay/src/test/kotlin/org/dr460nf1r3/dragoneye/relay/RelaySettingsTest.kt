package org.dr460nf1r3.dragoneye.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI
import java.nio.file.Path
import java.time.Duration

private const val URL_WITH_LOGIN = "http://user:word@host" // trufflehog:ignore

class RelaySettingsTest {
    private val required =
        mapOf(
            "DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE" to "/run/secret",
            "DRAGONEYE_RELAY_DATABASE" to "/var/lib/relay.db",
        )

    @Test
    fun `needs two values and listens only on this machine`() {
        val expected =
            RelaySettings(
                webhookSecretFile = Path.of("/run/secret"),
                accessTokenFile = null,
                users =
                    UserSettings(
                        Path.of("/var/lib/relay.db"),
                        groupsFile = null,
                        DeviceLimits(relay = 100, user = 10),
                    ),
                host = "127.0.0.1",
                port = 9095,
                retention = Duration.ofDays(30),
                alertmanager = null,
                fcm = null,
            )

        assertEquals(expected, RelaySettings.parse(required))
    }

    @Test
    fun `reads the optional values`() {
        val optional =
            mapOf(
                "DRAGONEYE_RELAY_HOST" to "::1",
                "DRAGONEYE_RELAY_PORT" to "80",
                "DRAGONEYE_RELAY_RETENTION_DAYS" to "7",
                "DRAGONEYE_RELAY_ALERTMANAGER_URL" to "http://alertmanager:9093/path",
                "DRAGONEYE_RELAY_MAX_DEVICES" to "3",
                "DRAGONEYE_RELAY_MAX_DEVICES_PER_USER" to "2",
                "DRAGONEYE_RELAY_ACCESS_TOKEN_FILE" to "/run/token",
                "DRAGONEYE_RELAY_GROUPS_FILE" to "/etc/groups.json",
            )

        val settings = RelaySettings.parse(required + optional)

        assertEquals(listOf("::1", 80, Duration.ofDays(7)), listOf(settings.host, settings.port, settings.retention))
        assertEquals(URI("http://alertmanager:9093/path"), settings.alertmanager)
        assertEquals(DeviceLimits(relay = 3, user = 2), settings.users.devices)
        assertEquals(
            listOf("/run/token", "/etc/groups.json").map(Path::of),
            listOf(settings.accessTokenFile, settings.users.groupsFile),
        )
    }

    @Test
    fun `FCM needs both of its files`() {
        val files =
            mapOf(
                "DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE" to "/run/account.json",
                "DRAGONEYE_RELAY_FCM_APP_FILE" to "/etc/google-services.json",
            )

        assertEquals(
            FcmFiles(serviceAccount = Path.of("/run/account.json"), app = Path.of("/etc/google-services.json")),
            RelaySettings.parse(required + files).fcm,
        )
        files.keys.forEach { missing ->
            listOf(files - missing, files + (missing to " ")).forEach { incomplete ->
                val error =
                    assertThrows(IllegalArgumentException::class.java) { RelaySettings.parse(required + incomplete) }
                assertEquals("$missing is not set", error.message)
            }
        }
    }

    @Test
    fun `names the value that is missing or wrong`() {
        required.keys.forEach { assertRefused(name = it, value = null) }
        assertRefused(name = "DRAGONEYE_RELAY_PORT", value = "http")
        assertRefused(name = "DRAGONEYE_RELAY_PORT", value = "70000")
        assertRefused(name = "DRAGONEYE_RELAY_RETENTION_DAYS", value = "0")
        assertRefused(name = "DRAGONEYE_RELAY_MAX_DEVICES", value = "0")
        assertRefused(name = "DRAGONEYE_RELAY_MAX_DEVICES_PER_USER", value = "1001")
        listOf("alertmanager:9093", "ftp://host", "http://", "a b", URL_WITH_LOGIN).forEach {
            assertRefused(name = "DRAGONEYE_RELAY_ALERTMANAGER_URL", value = it)
        }
    }

    private fun assertRefused(
        name: String,
        value: String?,
    ) {
        val environment = if (value == null) required - name else required + (name to value)
        val error = assertThrows(IllegalArgumentException::class.java) { RelaySettings.parse(environment) }
        assertTrue(error.message, name in error.message.orEmpty())
    }
}
