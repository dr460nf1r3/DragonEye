package org.dr460nf1r3.dragoneye.core.query.lezer

// Which stacks the parser follows. Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT).

private const val LONG_BUFFER = 500

internal fun List<ParseStack>.best(count: Int): List<ParseStack> =
    if (size <= count) this else sortedByDescending { it.score }.take(count)

/** The better one of two stacks that can only go the same way. */
internal fun List<ParseStack>.withoutDuplicates(): List<ParseStack> {
    val kept = mutableListOf<ParseStack>()
    forEach { stack ->
        val same = kept.firstOrNull { it.isSameAs(stack) }
        if (same == null || !same.isBetterThan(stack)) {
            kept -= setOfNotNull(same)
            kept += stack
        }
    }
    return kept
}

/** Adds the stack, or replaces a worse one at the same place. */
internal fun MutableList<ParseStack>.addBest(stack: ParseStack) {
    val same = indexOfFirst { it.position == stack.position && it.states == stack.states }
    when {
        same < 0 -> add(stack)
        this[same].score < stack.score -> this[same] = stack
    }
}

private fun ParseStack.isSameAs(other: ParseStack) =
    states == other.states || minOf(a = nodeCount, b = other.nodeCount) > LONG_BUFFER

private fun ParseStack.isBetterThan(other: ParseStack) =
    if (score == other.score) nodeCount > other.nodeCount else score > other.score
