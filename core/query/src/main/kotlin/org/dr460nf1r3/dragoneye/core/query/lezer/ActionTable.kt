package org.dr460nf1r3.dragoneye.core.query.lezer

/** The list of entries ends here, or the next number says where it goes on. */
internal const val END = 0xFFFF

private const val SHORT = 16
private const val ENTRY = 3
private const val CONTINUES = 1
private const val HAS_DEFAULT = 2
private const val AFTER_MARK = 2

/** The lists of tokens with their actions. Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT). */
internal class ActionTable(
    private val data: IntArray,
) {
    /** The numbers of the data up to the first end, which are the order of the tokens. */
    val precedence: List<Int> = data.takeWhile { it != END }

    fun entries(start: Int): Sequence<Entry> = positions(start).map { Entry(term = data[it], action = pairAt(it + 1)) }

    /** The action for a token that is not in the entries. */
    fun defaultAction(start: Int): Int? {
        val end = positions(start).lastOrNull()?.plus(ENTRY) ?: start
        return if (data[end + 1] == HAS_DEFAULT) pairAt(end + AFTER_MARK) else null
    }

    private fun positions(start: Int): Sequence<Int> = generateSequence(entryAt(start)) { entryAt(it + ENTRY) }

    // A mark can send the reader to another place, and an entry is always there.
    private fun entryAt(position: Int): Int? =
        when {
            data[position] != END -> position
            data[position + 1] == CONTINUES -> pairAt(position + AFTER_MARK)
            else -> null
        }

    private fun pairAt(position: Int) = data[position] or (data[position + 1] shl SHORT)

    data class Entry(
        val term: Int,
        val action: Int,
    )
}
