package org.dr460nf1r3.dragoneye.core.dashboard.regex

import kotlin.math.sign

internal const val EMPTY: Int = -1

/**
 * Where a search is, and the ways that it can still try. The ways are in a list and not on the stack of the thread, so
 * a long text cannot overflow it.
 */
internal class SearchState(
    slots: Int,
) {
    val slots: IntArray = IntArray(slots)

    private val ways = IntStack()
    private val changes = IntStack()

    var position: Int = 0

    val openWays: Int get() = ways.size
    val madeChanges: Int get() = changes.size

    fun startAt(position: Int) {
        slots.fill(EMPTY)
        ways.cutTo(0)
        changes.cutTo(0)
        this.position = position
    }

    fun change(
        slot: Int,
        value: Int,
    ) {
        changes.push(slots[slot])
        changes.push(slot)
        slots[slot] = value
    }

    fun clear(slots: IntRange) {
        slots.forEach { change(it, value = EMPTY) }
    }

    fun undoTo(size: Int) {
        while (changes.size > size) {
            val slot = changes.pop()
            slots[slot] = changes.pop()
        }
    }

    /** With [spare] signs, the way gives them back one by one. The number is negative for a search to the left. */
    fun keepWay(
        next: Int,
        spare: Int = 0,
    ) {
        ways.push(changes.size)
        ways.push(position)
        ways.push(spare)
        ways.push(next)
    }

    fun forgetWaysAfter(size: Int) {
        ways.cutTo(size)
    }

    /** Goes back to the last way, and gives the instruction that starts it. */
    fun goBack(): Int {
        val next = ways.pop()
        val spare = ways.pop()
        position = ways.pop()
        undoTo(ways.pop())
        if (spare != 0) {
            position -= spare.sign
            if (spare != spare.sign) keepWay(next, spare - spare.sign)
        }
        return next
    }
}
