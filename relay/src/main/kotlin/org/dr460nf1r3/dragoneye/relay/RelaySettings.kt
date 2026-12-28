package org.dr460nf1r3.dragoneye.relay

import java.net.URI
import java.nio.file.Path
import java.time.Duration

/** The environment variables of the relay, which all start with `DRAGONEYE_RELAY_`. */
data class RelaySettings(
    val webhookSecretFile: Path,
    /** Null if each user has an own token. */
    val accessTokenFile: Path?,
    val users: UserSettings,
    val host: String,
    val port: Int,
    val retention: Duration,
    /** Without it the relay does not see the end of an alert during a silence. */
    val alertmanager: URI?,
    /** Null without both variables, and the relay then offers only UnifiedPush. One without the other is an error. */
    val fcm: FcmFiles?,
) {
    companion object {
        private const val PORT = 9095
        private const val LAST_PORT = 65_535
        private const val MONTH = 30
        private const val CENTURY = 36_500

        /** Fails with a message for the operator if a value is missing or wrong. */
        fun parse(environment: Map<String, String>): RelaySettings {
            val values = EnvironmentValues(environment)
            return RelaySettings(
                webhookSecretFile = values.requiredPath("WEBHOOK_SECRET_FILE"),
                accessTokenFile = values.path("ACCESS_TOKEN_FILE"),
                users = UserSettings.parse(environment),
                host = values.text("HOST") ?: "127.0.0.1",
                port = values.number(name = "PORT", default = PORT, limit = LAST_PORT),
                retention =
                    Duration.ofDays(values.number(name = "RETENTION_DAYS", default = MONTH, limit = CENTURY).toLong()),
                alertmanager = values.address("ALERTMANAGER_URL"),
                fcm = values.fcmFiles(),
            )
        }
    }
}
