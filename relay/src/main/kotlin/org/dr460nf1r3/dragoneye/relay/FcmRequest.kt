package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage

/** The body of `messages:send`. A high priority wakes a phone that sleeps. */
@Serializable
internal data class FcmRequest(
    private val message: Message,
) {
    fun toJson(): String = Json.encodeToString(this)

    @Serializable
    data class Message(
        val fid: String,
        val data: Map<String, String>,
        val android: Android,
    )

    @Serializable
    data class Android(
        val priority: String,
        val ttl: String,
    )

    companion object {
        fun sending(
            message: PushMessage,
            endpoint: PushEndpoint.Fcm,
        ): FcmRequest =
            FcmRequest(
                Message(
                    fid = endpoint.installation,
                    data = mapOf(PushMessage.DATA_KEY to message.toJson()),
                    android = Android(priority = "HIGH", ttl = "${MESSAGE_LIFE.toSeconds()}s"),
                ),
            )
    }
}
