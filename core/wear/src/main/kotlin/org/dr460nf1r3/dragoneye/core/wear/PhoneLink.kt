package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.Flow

/** The name by which the watch finds a phone that has the app. The resources of `wear:phone` repeat it. */
public const val PHONE_CAPABILITY: String = "dragoneye_phone"

/** The way of the watch to the phone. */
public interface PhoneLink {
    /** Emits what the watch has at once, and again after each change. */
    public val data: Flow<PhoneData>

    /** Also works while the app of the phone is closed. It never sends a request again. */
    public suspend fun send(request: WatchRequest): PhoneReply

    /** Opens the app of the phone. False if no connected phone has the app. */
    public suspend fun open(target: PhoneTarget): Boolean
}
