package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * One profile on one phone, as its relay knows it. The app makes a new one for each relay, so that two relays cannot
 * find out that they have the same phone.
 */
@JvmInline
@Serializable
public value class DeviceId(
    public val value: String,
) {
    public val isValid: Boolean
        get() = FORMAT.matches(value)

    public companion object {
        /**
         * The relay answers a `DELETE` at this path, followed by the ID, and a `PUT` with a [PushEndpoint] of an app
         * from before [DeviceRegistration].
         */
        public const val PATH: String = "/api/v1/devices"
        private val FORMAT = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")

        public fun random(): DeviceId = DeviceId(UUID.randomUUID().toString())
    }
}
