package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

@Serializable
public data class SeverityRule(
    /** Outside the quiet hours. */
    val usual: Delivery,
    val quiet: Delivery,
)
