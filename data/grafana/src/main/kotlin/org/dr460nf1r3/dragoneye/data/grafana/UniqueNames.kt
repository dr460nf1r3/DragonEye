package org.dr460nf1r3.dragoneye.data.grafana

/** An imported dashboard can have two items with the same ID, or an item without one, which gets the name [unnamed]. */
internal class UniqueNames(
    private val unnamed: String,
) {
    private val used = mutableSetOf<String>()

    // The next number for a name, so many equal names do not count from the start each time.
    private val numbers = mutableMapOf<String, Int>()

    fun next(name: String?): String {
        val base = name ?: unnamed
        if (used.add(base)) return base
        var number = numbers[base] ?: 2
        while (!used.add("$base-$number")) number++
        numbers[base] = number + 1
        return "$base-$number"
    }
}
