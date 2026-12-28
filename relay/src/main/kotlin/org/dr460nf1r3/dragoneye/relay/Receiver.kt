package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher

/** A device with all that decides which alerts it gets. */
data class Receiver(
    val device: Device,
    val user: RelayUser,
    /** What the user set for this device. */
    val matchers: List<LabelMatcher>,
)
