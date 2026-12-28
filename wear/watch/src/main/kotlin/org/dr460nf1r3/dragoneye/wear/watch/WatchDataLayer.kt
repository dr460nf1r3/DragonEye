package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.Flow

/** The part of the Data Layer that the watch uses. A test has no Google Play services. */
internal interface WatchDataLayer {
    /** Emits at once, and after each change of an item whose path has this [start]. */
    fun changes(start: String): Flow<Unit>

    /** The content of all items whose path has this [start], from each phone. Null if the read failed. */
    suspend fun items(start: String): List<ByteArray>?

    /** Deletes the items whose path has this [start]. */
    suspend fun delete(start: String)

    /** The connected phone with the [capability], or null. */
    suspend fun phoneWith(capability: String): String?

    /** Whether no phone of this watch has the [capability], also not a phone out of reach. False if nobody knows. */
    suspend fun isGone(capability: String): Boolean

    /** The answer, or null if there is none. It waits for at most one minute, as Google Play services do. */
    suspend fun request(
        phone: String,
        path: String,
        content: ByteArray,
    ): ByteArray?

    /** Opens the [uri] on the [phone]. False if the phone did not take it. */
    suspend fun open(
        phone: String,
        uri: String,
    ): Boolean
}
