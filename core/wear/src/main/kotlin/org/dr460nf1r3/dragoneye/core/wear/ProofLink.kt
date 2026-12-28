package org.dr460nf1r3.dragoneye.core.wear

import kotlinx.coroutines.flow.Flow

/** The way of the proof build to the phone. [PhoneLink] replaces it. */
public interface ProofLink {
    /** The newest state that a phone wrote, or null. It is stored on the watch, so it needs no connection. */
    public val proof: Flow<SyncProof?>

    /** Lets the phone write again, also while the app of the phone is closed. */
    public suspend fun ask(): PhoneAnswer
}
