package org.dr460nf1r3.dragoneye.relay

import java.net.URI
import java.nio.file.Path

private const val PREFIX = "DRAGONEYE_RELAY_"

/** The variables of the [environment] without their prefix. An error has a message for the operator. */
internal class EnvironmentValues(
    environment: Map<String, String>,
) {
    private val values = environment.filterValues(String::isNotBlank)

    fun text(name: String): String? = values[PREFIX + name]

    fun path(name: String): Path? = text(name)?.let(Path::of)

    fun requiredPath(name: String): Path = requireNotNull(path(name)) { "$PREFIX$name is not set" }

    fun fcmFiles(): FcmFiles? {
        val names = listOf("FCM_SERVICE_ACCOUNT_FILE", "FCM_APP_FILE")
        if (names.all { text(it) == null }) return null
        val (serviceAccount, app) = names.map(::requiredPath)
        return FcmFiles(serviceAccount = serviceAccount, app = app)
    }

    fun address(name: String): URI? =
        text(name)?.let { text ->
            val address = runCatching { URI(text) }.getOrDefault(URI(""))
            val isServer = address.host != null && address.scheme in setOf("http", "https")
            require(isServer && address.userInfo == null) {
                "$PREFIX$name must be a URL with http or https, without a user name"
            }
            address
        }

    fun number(
        name: String,
        default: Int,
        limit: Int,
    ): Int {
        val text = text(name) ?: return default
        val number = text.toIntOrNull()
        require(number != null && number in 1..limit) { "$PREFIX$name must be a number from 1 to $limit" }
        return number
    }
}
