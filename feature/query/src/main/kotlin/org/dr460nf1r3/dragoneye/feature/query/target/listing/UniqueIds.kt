package org.dr460nf1r3.dragoneye.feature.query.target.listing

/** An id for each item, which stays the same when another item comes or goes. A number tells equal names apart. */
internal fun <T> List<T>.uniqueIds(name: (T) -> String): List<String> {
    val seen = mutableMapOf<String, Int>()
    return map { item ->
        val text = name(item)
        val number = (seen[text] ?: 0) + 1
        seen[text] = number
        "$text#$number"
    }
}
