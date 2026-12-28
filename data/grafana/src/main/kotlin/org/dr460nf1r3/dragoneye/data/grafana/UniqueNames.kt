package org.dr460nf1r3.dragoneye.data.grafana

/** An imported dashboard can have two items with the same ID, or an item without one, which gets the name [unnamed]. */
internal class UniqueNames(
    private val unnamed: String,
) {
    private val used = mutableSetOf<String>()

    fun next(name: String?): String {
        val base = name ?: unnamed
        val copies = generateSequence(2) { it + 1 }.map { "$base-$it" }
        return (sequenceOf(base) + copies).first(used::add)
    }
}
