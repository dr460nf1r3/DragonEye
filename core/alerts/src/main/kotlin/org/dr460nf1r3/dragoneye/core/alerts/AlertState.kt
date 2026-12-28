package org.dr460nf1r3.dragoneye.core.alerts

/** An alert that is suppressed for more than one reason has the first one in this order. */
public enum class AlertState {
    ACTIVE,
    SILENCED,
    INHIBITED,

    /** A time interval of the route suppresses the notification. */
    MUTED,

    /** Alertmanager received the alert, but did not compare it with the silences yet. */
    UNPROCESSED,
}
