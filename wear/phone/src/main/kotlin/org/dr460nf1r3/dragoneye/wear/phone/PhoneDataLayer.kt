package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.Flow

/** The part of the Data Layer that the phone uses. It has the items of all nodes. */
internal interface PhoneDataLayer {
    /** Emits at once, and again when [watches] can have a new answer. */
    val watchChanges: Flow<Unit>

    /** The nodes with the watch app, also while they are not connected. Null if nothing answers. */
    suspend fun watches(): Set<String>?

    /** The node of this phone. Null if nothing answers. */
    suspend fun ownNode(): String?

    /** The content of each item of the [node] by its path. Null if nothing answers. */
    suspend fun items(
        node: String,
        prefix: String,
    ): Map<String, ByteArray>?

    /** Replaces the item of this phone at the [path]. False if Google Play services did not take it. */
    suspend fun put(
        path: String,
        content: ByteArray,
    ): Boolean

    /** False if Google Play services did not do it. */
    suspend fun delete(
        node: String,
        path: String,
    ): Boolean
}
