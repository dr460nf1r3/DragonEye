package org.dr460nf1r3.dragoneye.core.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/** The app keeps these types in files. A changed name makes the file of an older version unreadable. */
class StoredFormatTest {
    private val stored =
        """
        {
          "id": "a1", "name": "Home", "login": {"type": "oidc", "issuer": "https://auth.example.org", "clientId": "dragoneye"},
          "grafanaUrl": "https://grafana.example.org", "prometheusUid": "prometheus",
          "alertmanagerUid": "alertmanager", "relayUrl": null, "areUserCertificatesTrusted": true
        }
        """.trimIndent()

    @Test
    fun `reads a profile from before the logs`() {
        val profile =
            Profile(
                id = ProfileId("a1"),
                name = "Home",
                login = LoginMethod.Oidc(issuer = "https://auth.example.org", clientId = "dragoneye"),
                grafanaUrl = "https://grafana.example.org",
                prometheusUid = "prometheus",
                alertmanagerUid = "alertmanager",
                relayUrl = null,
                areUserCertificatesTrusted = true,
                lokiUid = null,
            )

        assertEquals(profile, Json.decodeFromString<Profile>(stored))
    }

    @Test
    fun `reads the stored silence rules`() {
        val stored = """{"acknowledgementMinutes":45,"confirmationLimit":3}"""

        assertEquals(
            SilenceRules(acknowledgementMinutes = 45, confirmationLimit = 3),
            Json.decodeFromString<SilenceRules>(stored),
        )
    }

    @Test
    fun `keeps the Loki data source`() {
        val profile = Json.decodeFromString<Profile>(stored).copy(lokiUid = "logs")

        val written = Json.encodeToString(profile)
        val fields = Json.parseToJsonElement(written).jsonObject

        assertEquals("logs", fields.getValue("lokiUid").jsonPrimitive.content)
        assertEquals(profile, Json.decodeFromString<Profile>(written))
    }

    @Test
    fun `keeps the choice to have no Loki data source`() {
        val profile = Json.decodeFromString<Profile>(stored)

        val written = Json.encodeToString(profile.copy(isLokiDeclined = true))
        val fields = Json.parseToJsonElement(written).jsonObject

        assertEquals(false, profile.isLokiDeclined)
        assertEquals("true", fields.getValue("isLokiDeclined").jsonPrimitive.content)
        assertEquals(true, Json.decodeFromString<Profile>(written).isLokiDeclined)
    }

    @Test
    fun `keeps each login method`() {
        val oidc =
            LoginMethod.Oidc(
                issuer = "https://auth.example.org",
                clientId = "app",
                scopes = listOf("openid"),
                parameters = mapOf("audience" to "grafana"),
                bearer = BearerToken.ID,
            )
        val fields =
            """"type":"oidc","issuer":"https://auth.example.org","clientId":"app","scopes":["openid"],""" +
                """"parameters":{"audience":"grafana"},"bearer":"id""""
        val stored =
            mapOf(
                "{$fields}" to oidc,
                """{$fields,"redirect":"doubleSlash"}""" to oidc.copy(redirect = RedirectUri.DOUBLE_SLASH),
                """{"type":"password"}""" to LoginMethod.Password,
                """{"type":"serviceAccount"}""" to LoginMethod.ServiceAccount,
            )

        stored.forEach { (text, method) ->
            assertEquals(method, Json.decodeFromString<LoginMethod>(text))
            assertEquals(text, Json.encodeToString<LoginMethod>(method))
        }
    }

    @Test
    fun `keeps the appearance`() {
        val stored =
            mapOf(
                """{"colors":"brand","mode":"dark"}""" to Appearance(ThemeColors.BRAND, ThemeMode.DARK),
                """{"mode":"light"}""" to Appearance(mode = ThemeMode.LIGHT),
                "{}" to Appearance(ThemeColors.WALLPAPER, ThemeMode.SYSTEM),
            )

        stored.forEach { (text, appearance) ->
            assertEquals(appearance, Json.decodeFromString<Appearance>(text))
            assertEquals(text, Json.encodeToString(appearance))
        }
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
