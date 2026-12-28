package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** What the app tells its relay about a device. A new property needs a default value, because an older app has none. */
@Serializable
public data class DeviceRegistration(
    val endpoint: PushEndpoint,
    /** The device only gets the alerts that match all of them. */
    val matchers: List<LabelMatcher> = emptyList(),
) {
    public companion object {
        /** The relay answers a `PUT` with this class at this path, followed by the ID of the device. */
        public const val PATH: String = "/api/v2/devices"
    }
}
