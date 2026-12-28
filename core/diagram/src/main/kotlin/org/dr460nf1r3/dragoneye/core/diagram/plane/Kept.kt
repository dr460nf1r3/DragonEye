package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.collection.LruCache

/** Calculates a value at its first use, and keeps the [most] values that were used last. */
internal class Kept<Key : Any, Value : Any>(
    most: Int,
    private val valueOf: (Key) -> Value,
) {
    private val cache = LruCache<Key, Value>(most)

    operator fun get(key: Key): Value = cache[key] ?: valueOf(key).also { cache.put(key, it) }
}
