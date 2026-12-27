package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.Flow

/** The name by which the watch finds a phone that has the app. The resources of `wear:phone` repeat it. */
public const val PHONE_CAPABILITY: String = "dragoneye_phone"

/** The way of the watch to the phone. */
public interface PhoneLink {
    /** The newest state that a phone wrote, or null. It is stored on the watch, so it needs no connection. */
    public val proof: Flow<SyncProof?>

    /** Lets the phone write again, also while the app of the phone is closed. */
    public suspend fun ask(): PhoneAnswer
}
