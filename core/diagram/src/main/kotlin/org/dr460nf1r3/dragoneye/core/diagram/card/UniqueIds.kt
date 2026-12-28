package org.dr460nf1r3.dragoneye.core.diagram.card

/** The first one of equal [ids] stays as it is. The others get a number, and never the ID of another element. */
internal fun uniqueIds(ids: List<String>): List<String> {
    val taken = ids.toHashSet()
    val counts = HashMap<String, Int>()
    return ids.map { id ->
        var count = counts[id] ?: 0
        var unique = id
        while (count > 0 && !taken.add(unique)) unique = "${id}_${count++}"
        counts[id] = count.coerceAtLeast(1)
        unique
    }
}
