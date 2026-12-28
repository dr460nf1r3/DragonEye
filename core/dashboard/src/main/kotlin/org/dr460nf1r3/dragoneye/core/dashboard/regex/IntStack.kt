package org.dr460nf1r3.dragoneye.core.dashboard.regex

private const val FIRST_SIZE = 64

/** A stack of numbers without an object for each of them. */
internal class IntStack {
    private var values = IntArray(FIRST_SIZE)

    var size: Int = 0
        private set

    fun push(value: Int) {
        if (size == values.size) values = values.copyOf(size * 2)
        values[size++] = value
    }

    fun pop(): Int = values[--size]

    fun cutTo(size: Int) {
        this.size = size
    }
}
