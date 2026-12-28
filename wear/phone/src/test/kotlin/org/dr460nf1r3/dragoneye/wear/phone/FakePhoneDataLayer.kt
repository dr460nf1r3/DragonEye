package org.dr460nf1r3.dragoneye.wear.phone

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal const val WATCH = "watch"
internal const val PHONE = "phone"

/** Has the items of all nodes, as the real one. */
internal class FakePhoneDataLayer : PhoneDataLayer {
    private val nodes = MutableStateFlow<Set<String>?>(setOf(WATCH))

    /** The items by their node and path. */
    val contents = MutableStateFlow<Map<Pair<String, String>, ByteArray>>(emptyMap())

    /** Null if Google Play services do not answer. */
    var watches by nodes::value

    /** Google Play services do nothing with the items while it is true. */
    var isBroken = false

    override val watchChanges: Flow<Unit> = nodes.map { }

    override suspend fun watches(): Set<String>? = watches

    override suspend fun ownNode(): String = PHONE

    override suspend fun items(
        node: String,
        prefix: String,
    ): Map<String, ByteArray>? =
        contents.value
            .filterKeys { it.first == node && it.second.startsWith(prefix) }
            .mapKeys { it.key.second }
            .takeUnless { isBroken }

    override suspend fun put(
        path: String,
        content: ByteArray,
    ): Boolean {
        if (!isBroken) putFrom(node = PHONE, path = path, content = content)
        return !isBroken
    }

    override suspend fun delete(
        node: String,
        path: String,
    ): Boolean {
        if (!isBroken) contents.update { it - (node to path) }
        return !isBroken
    }

    fun putFrom(
        node: String,
        path: String,
        content: ByteArray,
    ) {
        val key = node to path
        contents.update { it + (key to content) }
    }
}
