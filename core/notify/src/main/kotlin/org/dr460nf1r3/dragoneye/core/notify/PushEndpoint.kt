package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.net.URI
import java.net.URISyntaxException

private const val MAX_LENGTH = 2_000
private const val NO_PORT = -1
private val PORTS = 1..65_535
private val INSTALLATION = Regex("[A-Za-z0-9_-]{1,200}")
private val UNCOMPRESSED_POINT = Regex("B[A-P][A-Za-z0-9_-]{85}")
private val AUTH = Regex("[A-Za-z0-9_-]{22}")

/**
 * Where the relay sends the messages for one device. Who knows an endpoint can wake the phone, so its text does not
 * have the address.
 */
@Serializable
public sealed interface PushEndpoint {
    public val way: PushWay

    /** False for a value that no push service gives. */
    public val isValid: Boolean

    @Serializable
    @SerialName("fcm")
    public data class Fcm(
        /** The Firebase installation ID, which replaced the registration token. */
        val installation: String,
    ) : PushEndpoint {
        override val way: PushWay
            get() = PushWay.FCM

        override val isValid: Boolean
            get() = INSTALLATION.matches(installation)

        override fun toString(): String = "Fcm"
    }

    /** A Web Push subscription. The keys are base64url without padding, as the connector gives them. */
    @Serializable
    @SerialName("unifiedpush")
    public data class UnifiedPush(
        val url: String,
        /** The uncompressed point on the curve P-256. */
        val publicKey: String,
        /** The 16 bytes of the authentication secret of RFC 8291. */
        val auth: String,
    ) : PushEndpoint {
        override val way: PushWay
            get() = PushWay.UNIFIED_PUSH

        override val isValid: Boolean
            get() =
                url.length <= MAX_LENGTH && isHttps(url) && UNCOMPRESSED_POINT.matches(publicKey) &&
                    AUTH.matches(auth)

        override fun toString(): String = "UnifiedPush"
    }
}

private fun isHttps(url: String): Boolean =
    try {
        URI(url).run { scheme == "https" && host != null && userInfo == null && (port == NO_PORT || port in PORTS) }
    } catch (_: URISyntaxException) {
        false
    }
