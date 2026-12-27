package org.dr460nf1r3.dragoneye.core.query.lezer

private const val MAX_FORCED = 10
private const val MAX_INSERTED = 4
private const val DAMPEN_DEPTH = 40
private const val MAX_DEPTH = 100

/** Changes the stacks that cannot read their token. Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT). */
internal class Recovery(
    private val grammar: Grammar,
    private val length: Int,
    /** Moves a stack until it is over a token, and gives false if it cannot. */
    private val moveOver: (ParseStack) -> Boolean,
) {
    /** Adds the ways that go on to [next]. Gives the best stack at the end of the text if there is one. */
    fun recover(
        stopped: List<Stopped>,
        next: MutableList<ParseStack>,
    ): ParseStack? {
        val first = stopped.firstOrNull { it.stack.isDeadEnd }
        return stopped
            .asSequence()
            .filter { it === first || !it.stack.isDeadEnd }
            .filterNot { it === first && restart(it.stack, next) }
            .mapNotNull { change(it, next) }
            .maxByOrNull { it.score }
    }

    private fun restart(
        stack: ParseStack,
        next: MutableList<ParseStack>,
    ): Boolean {
        stack.restart()
        return goOn(stack, next)
    }

    private fun change(
        stop: Stopped,
        next: MutableList<ParseStack>,
    ): ParseStack? {
        val (stack, token) = stop
        val forced = stack.split()
        var steps = 0
        while (steps < MAX_FORCED && forced.forceReduction() && !goOn(forced, next)) steps++
        insertions(stack, token.term).forEach { goOn(stack.insertedBefore(it), next) }
        val isAtEnd = stack.position == length
        if (!isAtEnd) {
            val isEmpty = token.end == stack.position
            stack.delete(if (isEmpty) ParseStack.Token(term = ERROR, end = token.end + 1) else token)
            next.addBest(stack)
        }
        return forced.takeIf { isAtEnd }
    }

    private fun goOn(
        stack: ParseStack,
        next: MutableList<ParseStack>,
    ): Boolean = moveOver(stack).also { if (it) next.addBest(stack) }

    // The states after an inserted token. Those that can read the token of the text come first if there are many.
    private fun insertions(
        stack: ParseStack,
        token: Int,
    ): List<Int> {
        val depth = stack.states.size - 1
        val states = grammar.nextStates(stack.state)
        val fitting =
            states.filter { it != stack.state && grammar.actionFor(state = it, terminal = token) != null }
        val usable =
            when {
                depth >= MAX_DEPTH -> emptyList()
                depth >= DAMPEN_DEPTH -> fitting
                states.size > MAX_INSERTED -> (fitting + states).distinct()
                else -> states
            }
        return usable.filter { it != stack.state }.take(MAX_INSERTED)
    }

    /** A stack that has no action for its token. */
    data class Stopped(
        val stack: ParseStack,
        val token: ParseStack.Token,
    )
}
