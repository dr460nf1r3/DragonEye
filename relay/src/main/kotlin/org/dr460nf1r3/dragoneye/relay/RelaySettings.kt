package org.dr460nf1r3.dragoneye.relay

import java.net.URI
import java.nio.file.Path
import java.time.Duration

private const val PREFIX = "DRAGONEYE_RELAY_"

/** The environment variables of the relay, which all start with `DRAGONEYE_RELAY_`. */
data class RelaySettings(
    val webhookSecretFile: Path,
    val accessTokenFile: Path,
    val database: Path,
    val host: String,
    val port: Int,
    val retention: Duration,
    /** Without it the relay does not see the end of an alert during a silence. */
    val alertmanager: URI?,
    /** Null without both variables, and the relay then offers only UnifiedPush. One without the other is an error. */
    val fcm: FcmFiles?,
    /** The relay refuses a new device above it, because each one costs memory and a message for each webhook. */
    val maxDevices: Int,
) {
    companion object {
        private const val PORT = 9095
        private const val LAST_PORT = 65_535
        private const val MONTH = 30
        private const val CENTURY = 36_500
        private const val THOUSAND = 1_000

        /** Fails with a message for the operator if a value is missing or wrong. */
        fun parse(environment: Map<String, String>): RelaySettings {
            val values = environment.filterValues { it.isNotBlank() }
            return RelaySettings(
                webhookSecretFile = Path.of(values.require("WEBHOOK_SECRET_FILE")),
                accessTokenFile = Path.of(values.require("ACCESS_TOKEN_FILE")),
                database = Path.of(values.require("DATABASE")),
                host = values["${PREFIX}HOST"] ?: "127.0.0.1",
                port = values.number(name = "PORT", default = PORT, limit = LAST_PORT),
                retention =
                    Duration.ofDays(values.number(name = "RETENTION_DAYS", default = MONTH, limit = CENTURY).toLong()),
                alertmanager = values.address("ALERTMANAGER_URL"),
                fcm = values.fcmFiles(),
                maxDevices =
                    values.number(name = "MAX_DEVICES", default = DeviceStore.DEFAULT_LIMIT, limit = THOUSAND),
            )
        }

        private fun Map<String, String>.require(name: String): String =
            requireNotNull(this[PREFIX + name]) { "$PREFIX$name is not set" }

        private fun Map<String, String>.fcmFiles(): FcmFiles? {
            val names = listOf("FCM_SERVICE_ACCOUNT_FILE", "FCM_APP_FILE")
            if (names.none { PREFIX + it in this }) return null
            val (serviceAccount, app) = names.map { Path.of(require(it)) }
            return FcmFiles(serviceAccount = serviceAccount, app = app)
        }

        private fun Map<String, String>.address(name: String): URI? =
            this[PREFIX + name]?.let { text ->
                val address = runCatching { URI(text) }.getOrDefault(URI(""))
                val isServer = address.host != null && address.scheme in setOf("http", "https")
                require(isServer && address.userInfo == null) {
                    "$PREFIX$name must be a URL with http or https, without a user name"
                }
                address
            }

        private fun Map<String, String>.number(
            name: String,
            default: Int,
            limit: Int,
        ): Int {
            val text = this[PREFIX + name] ?: return default
            val number = text.toIntOrNull()
            require(number != null && number in 1..limit) { "$PREFIX$name must be a number from 1 to $limit" }
            return number
        }
    }
}
