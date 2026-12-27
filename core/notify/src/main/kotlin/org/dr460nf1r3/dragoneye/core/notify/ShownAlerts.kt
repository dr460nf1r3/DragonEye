package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/**
 * The alerts for which the user saw a notification, with the time of their start. An alert that is not here is new, and
 * so is one that started again.
 */
public typealias ShownAlerts = Map<
    NotificationKey,
    Map<
        Fingerprint,
        @Serializable(InstantSerializer::class)
        Instant,
    >,
>
