package org.dr460nf1r3.dragoneye.core.query.lezer

/** Each record of a buffer has four numbers. */
internal const val RECORD = 4

private const val START = -3
private const val STOP = -2
private const val SIZE = -1

/**
 * The nodes of a parse, each one after its children. A record is the term, the start, the end and the number of
 * numbers of the node with its children.
 * Ported from `src/stack.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
internal class NodeBuffer(
    /** The number of numbers in the buffers before this one. */
    val base: Int,
    private val previous: NodeBuffer?,
    private val numbers: MutableList<Int> = mutableListOf(),
) {
    val size: Int
        get() = numbers.size
    val end: Int
        get() = base + numbers.size

    fun append(
        term: Int,
        start: Int,
        end: Int,
        size: Int = RECORD,
    ) {
        numbers += listOf(term, start, end, size)
    }

    /** Joins the error with the one before it. False if it needs a record of its own. */
    fun joinError(
        start: Int,
        end: Int,
    ): Boolean {
        val top = numbers.size
        val isError = top > 0 && numbers[top - RECORD] == ERROR
        val isTouching = isError && start != end && numbers[top + STOP] >= start
        if (isTouching) numbers[top + STOP] = end
        return if (start == end) isError else isTouching
    }

    /** Puts the node before the skipped nodes that start after its end, for example a comment. */
    fun insert(record: Record) {
        var index = numbers.size
        var remaining = record.size
        val isMovable = index > 0 && numbers[index - RECORD] != ERROR
        while (isMovable && index > 0 && numbers[index + STOP] > record.end) {
            index -= RECORD
            if (remaining > RECORD) remaining -= RECORD
        }
        numbers.addAll(index, listOf(record.term, record.start, record.end, remaining))
    }

    /** Gives a buffer that goes on after this one, so both can grow. The nodes after [position] move to it. */
    fun fork(position: Int): NodeBuffer {
        var kept = numbers.size
        if (kept > 0 && numbers[kept - RECORD] == ERROR) kept -= RECORD
        while (kept > 0 && numbers[kept + STOP] > position) kept -= RECORD
        var parent: NodeBuffer? = this
        while (parent != null && parent.base == base + kept) parent = parent.previous
        return NodeBuffer(base = base + kept, previous = parent, numbers = numbers.drop(kept).toMutableList())
    }

    /** All records, the last one first. */
    fun records(): Sequence<Record> =
        sequence {
            var buffer: NodeBuffer? = this@NodeBuffer
            var position = end
            while (buffer != null) {
                while (position > buffer.base) {
                    yield(buffer.record(position))
                    position -= RECORD
                }
                buffer = buffer.previous
            }
        }

    private fun record(position: Int): Record {
        val index = position - base
        return Record(
            term = numbers[index - RECORD],
            start = numbers[index + START],
            end = numbers[index + STOP],
            size = numbers[index + SIZE],
        )
    }

    data class Record(
        val term: Int,
        val start: Int,
        val end: Int,
        val size: Int,
    )
}
