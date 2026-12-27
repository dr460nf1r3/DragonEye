package org.dr460nf1r3.dragoneye.core.query.lezer

private const val RECOVERY_DISTANCE = 5
private const val STACKS_PER_STEP = 3
private const val MAX_STACKS = 12

/**
 * Reads a text with a grammar. A text with errors also gives a tree: the parser tries to end nodes, to insert and to
 * leave out tokens, and takes the way with the fewest changes.
 *
 * The original can also parse a changed text again in part and mixes languages. A query is too short for the first and
 * has no second language, so neither is here.
 * Ported from `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
internal class Parse(
    private val grammar: Grammar,
    private val text: String,
) {
    private val tokenizer = Tokenizer(grammar, text)
    private val recovery = Recovery(grammar, text.length, ::moveOver)
    private var stacks = listOf(ParseStack(grammar))
    private var position = 0
    private var recovering = 0

    fun tree(): SyntaxNode {
        var finished: ParseStack? = null
        while (finished == null) finished = moveOn()
        return SyntaxNode.from(grammar, text.length, finished.records().toList())
    }

    // Moves all stacks over one token. Gives the stack that has read the text to its end.
    private fun moveOn(): ParseStack? {
        val next = mutableListOf<ParseStack>()
        val stopped = moveAll(next)
        if (next.isEmpty()) {
            val complete = stopped.map { it.stack }.filter(::isFinished).maxByOrNull { it.score }
            if (complete != null) return complete
            if (recovering == 0) recovering = RECOVERY_DISTANCE
        }
        val forced = if (recovering > 0) recovery.recover(stopped, next)?.forceAll() else null
        if (forced == null) {
            stacks = pruned(next)
            position = stacks.minOf { it.position }
        }
        return forced
    }

    private fun isFinished(stack: ParseStack) =
        stack.position == text.length && grammar.hasFlag(stack.state, Grammar.StateFlag.ACCEPTING)

    private fun moveAll(next: MutableList<ParseStack>): List<Recovery.Stopped> {
        val stopped = mutableListOf<Recovery.Stopped>()
        val open = ArrayDeque(stacks)
        while (open.isNotEmpty()) {
            val stack = open.removeFirst()
            var token: ParseStack.Token? = null
            while (token == null && stack.position <= position) {
                token =
                    move(stack) { copy ->
                        val isAhead = copy.position > stack.position
                        if (isAhead) next += copy else open += copy
                    }
            }
            if (token == null) next += stack else stopped += Recovery.Stopped(stack, token)
        }
        return stopped
    }

    // Gives the token if the stack has no action for it. A stack with more than one action splits, or it takes the
    // first one if nothing wants the copies.
    private fun move(
        stack: ParseStack,
        onSplit: ((ParseStack) -> Unit)?,
    ): ParseStack.Token? {
        val reduction = grammar.reductionOf(stack.state)
        if (reduction != null) {
            stack.reduce(reduction)
            return null
        }
        val start = stack.position
        val (choices, token) = tokenizer.next(stack)
        if (onSplit != null) {
            choices.dropLast(1).forEach { choice ->
                val copy = stack.split()
                copy.apply(choice.action, choice.token, start)
                onSplit(copy)
            }
        }
        val last = if (onSplit == null) choices.firstOrNull() else choices.lastOrNull()
        last?.let { stack.apply(it.action, it.token, start) }
        return token.takeIf { last == null }
    }

    private fun moveOver(stack: ParseStack): Boolean {
        val start = stack.position
        var isStopped = false
        while (!isStopped && stack.position == start) isStopped = move(stack, onSplit = null) != null
        return !isStopped
    }

    private fun pruned(next: List<ParseStack>): List<ParseStack> {
        if (recovering == 0) return next.withoutDuplicates().best(MAX_STACKS)
        val best = next.best(if (recovering == 1) 1 else recovering * STACKS_PER_STEP)
        if (best.any { it.reducedTo > position }) recovering--
        return best
    }
}
