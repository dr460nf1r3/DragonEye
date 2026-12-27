package org.dr460nf1r3.dragoneye.wear.watch

import kotlinx.coroutines.flow.Flow

/** The part of the Data Layer that the watch uses. A test has no Google Play services. */
internal interface WatchDataLayer {
    /** The content of the items at the [path], one for each phone that wrote one. It emits after each change. */
    fun items(path: String): Flow<List<ByteArray>>

    /** The connected phone with the [capability], or null. */
    suspend fun phoneWith(capability: String): String?

    /** Waits for at most one minute, which is the limit of Google Play services. */
    suspend fun request(
        phone: String,
        path: String,
    ): Reply
}
