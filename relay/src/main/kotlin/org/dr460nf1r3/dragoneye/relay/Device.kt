package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint

/** One profile on one phone that wants the alerts of the relay. */
data class Device(
    val id: DeviceId,
    /** The ID of its [RelayUser]. */
    val user: Long,
    val endpoint: PushEndpoint,
)
