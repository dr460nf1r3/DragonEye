package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** What the user chose for a profile. */
@Serializable
public enum class PushChoice(
    /** The best one is first. */
    internal vararg val ways: PushWay,
) {
    /** FCM if the relay and the phone have it, or UnifiedPush. Without a relay the app polls. */
    AUTOMATIC(PushWay.FCM, PushWay.UNIFIED_PUSH),
    FCM(PushWay.FCM),
    UNIFIED_PUSH(PushWay.UNIFIED_PUSH),

    /** No notifications, also not from polling. */
    OFF,
}
