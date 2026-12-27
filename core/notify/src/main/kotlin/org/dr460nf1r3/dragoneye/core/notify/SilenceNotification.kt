package org.dr460nf1r3.dragoneye.core.notify

import org.dr460nf1r3.dragoneye.core.alerts.Silence

/** The notification of one silence that ends soon. */
public data class SilenceNotification(
    val silence: Silence,
    /** Never [Delivery.NONE]. */
    val delivery: Delivery,
    /** True if the user saw it before. It must then not bring back a notification that the user removed. */
    val isUpdateOnly: Boolean,
    /** Whether the user of the profile created the silence. */
    val isOwn: Boolean = false,
)
