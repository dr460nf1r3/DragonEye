package org.dr460nf1r3.dragoneye.core.lezer

private const val ACCEPTED_AT = 3
private const val RANGE = 3
private const val STOPPED = -1

/** Reads the token at a position. Ported from `src/token.ts` and `src/parse.ts` of `@lezer/lr` 1.4.10 (MIT). */
internal class Tokenizer(
    private val grammar: Grammar,
    private val text: String,
) {
    private val latest = mutableMapOf<Int, Reading>()

    /** The actions of the stack for the token at its position. More than one if the text has more than one meaning. */
    fun next(stack: ParseStack): Step {
        val mask = grammar.slot(stack.state, Grammar.Slot.TOKENIZERS)
        val groups = grammar.tokenGroups.filter { mask and (1 shl it) != 0 }.iterator()
        val actions = mutableListOf<Choice>()
        var main: ParseStack.Token? = null
        while (actions.isEmpty() && groups.hasNext()) {
            val found = cached(stack, groups.next(), mask) ?: continue
            found.alternative?.let { actions.add(stack, ParseStack.Token(term = it, end = found.token.end)) }
            actions.add(stack, found.token)
            main = found.token
        }
        if (main == null && stack.position == text.length) {
            main = ParseStack.Token(term = grammar.eofTerm, end = text.length)
            actions.add(stack, main)
        }
        val unknown = ParseStack.Token(term = ERROR, end = (stack.position + 1).coerceAtMost(text.length))
        return Step(actions, main ?: unknown)
    }

    private fun MutableList<Choice>.add(
        stack: ParseStack,
        token: ParseStack.Token,
    ) {
        for (slot in listOf(Grammar.Slot.ACTIONS, Grammar.Slot.SKIP)) {
            val start = grammar.slot(stack.state, slot)
            grammar.actions
                .entries(start)
                .filter { it.term == token.term }
                .forEach { add(it.action, token) }
            if (isEmpty()) grammar.actions.defaultAction(start)?.let { add(it, token) }
        }
    }

    private fun MutableList<Choice>.add(
        action: Int,
        token: ParseStack.Token,
    ) {
        if (none { it.action == action }) add(Choice(action, token))
    }

    // All stacks at one position share the token, also if a word has another meaning for each of them. The first stack
    // decides, and the way that the original repairs a broken query depends on it.
    private fun cached(
        stack: ParseStack,
        group: Int,
        mask: Int,
    ): Found? {
        val known = latest[group]?.takeIf { it.position == stack.position && it.mask == mask }
        val reading = known ?: Reading(stack.position, mask, read(stack, group))
        latest[group] = reading
        return reading.found
    }

    private fun read(
        stack: ParseStack,
        group: Int,
    ): Found? {
        val token = scan(stack.position, group) ?: return null
        val word = text.substring(startIndex = stack.position, endIndex = token.end)
        val special =
            grammar.specializers.takeIf { token.term == grammar.word }?.firstNotNullOfOrNull {
                it.find(word, stack::canShift)
            }
        return when {
            special == null -> Found(token, alternative = null)
            special.isAlternative -> Found(token, special.term)
            else -> Found(token.copy(term = special.term), alternative = null)
        }
    }

    // Runs the automaton of the token table and gives the longest token.
    private fun scan(
        start: Int,
        group: Int,
    ): ParseStack.Token? {
        val table = grammar.tokens
        val position = generateSequence(start) { it + 1 }.iterator()
        var accepted: ParseStack.Token? = null
        var state = 0
        while (state != STOPPED && table[state] and (1 shl group) != 0) {
            val end = position.next()
            accepted = accept(state = state, group = group, previous = accepted, position = end)
            state = follow(state, text.getOrNull(end)) ?: STOPPED
        }
        return accepted
    }

    private fun accept(
        state: Int,
        group: Int,
        previous: ParseStack.Token?,
        position: Int,
    ): ParseStack.Token? {
        val table = grammar.tokens
        return (state + ACCEPTED_AT until table[state + 1] step 2)
            .filter { table[it + 1] and (1 shl group) != 0 }
            .map { table[it] }
            .firstOrNull { previous == null || it == previous.term || overrides(term = it, previous = previous.term) }
            ?.let { ParseStack.Token(term = it, end = position) }
            ?: previous
    }

    // The table of the grammar has the ranges in the order of the characters. The end of the text has no range.
    private fun follow(
        state: Int,
        character: Char?,
    ): Int? {
        val table = grammar.tokens
        val first = table[state + 1]
        val ranges = first until first + table[state + 2] * RANGE step RANGE
        val code = character?.code ?: return null
        return ranges
            .firstOrNull { code >= table[it] && (table[it + 1] == 0 || code < table[it + 1]) }
            ?.let { table[it + 2] }
    }

    private fun overrides(
        term: Int,
        previous: Int,
    ): Boolean {
        val rank = grammar.actions.precedence.indexOf(previous)
        return rank < 0 || grammar.actions.precedence.indexOf(term) in 0 until rank
    }

    data class Step(
        val choices: List<Choice>,
        val token: ParseStack.Token,
    )

    data class Choice(
        val action: Int,
        val token: ParseStack.Token,
    )

    private data class Reading(
        val position: Int,
        val mask: Int,
        val found: Found?,
    )

    private data class Found(
        val token: ParseStack.Token,
        val alternative: Int?,
    )
}
