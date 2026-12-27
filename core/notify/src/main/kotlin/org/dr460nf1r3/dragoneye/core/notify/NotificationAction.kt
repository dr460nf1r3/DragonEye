package org.dr460nf1r3.dragoneye.core.notify

/** What the user can do in a notification. */
public enum class NotificationAction(
    /** True if it changes something in Alertmanager. */
    internal val isWrite: Boolean,
) {
    ACKNOWLEDGE(true),
    SILENCE_ONE_HOUR(true),
    OPEN(false),
}
