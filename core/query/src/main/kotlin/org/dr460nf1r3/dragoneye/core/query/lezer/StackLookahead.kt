package org.dr460nf1r3.dragoneye.core.query.lezer

// These functions look at the next steps of a stack and do not change it. Ported from `src/stack.ts` of `@lezer/lr`
// 1.4.10 (MIT).

/** The first state of the grammar cannot read the next token. */
internal val ParseStack.isDeadEnd: Boolean
    get() =
        states.size == 2 &&
            grammar.allActions(state).none() &&
            grammar.actions.defaultAction(grammar.slot(state, Grammar.Slot.ACTIONS)) == null

/** Whether the grammar permits the [term] next. */
internal fun ParseStack.canShift(term: Int): Boolean {
    val open = states.dropLast(1).toMutableList()
    var base = open.size
    var next = state
    var action = actionFor(next, term)
    while (action != null && action.isReduction) {
        if (action.depth == 0) {
            open += next
            base++
        } else {
            base -= action.depth - 1
        }
        next = grammar.goto(state = open[base - 1], term = action.value)
        action = actionFor(next, term)
    }
    return action != null
}

/** The reduction that ends the node before it is complete. Null if there is no node to end. */
internal fun ParseStack.forcedReduction(): Int? {
    val planned = grammar.slot(state, Grammar.Slot.FORCED_REDUCE)
    return when {
        !planned.isReduction -> null
        planned in grammar.allActions(state) || canReduce(depth = planned.depth, term = planned.value) -> planned
        else -> findReduction(state, shifts = 0, seen = mutableSetOf())
    }
}

private fun ParseStack.actionFor(
    state: Int,
    term: Int,
) = grammar.reductionOf(state) ?: grammar.actionFor(state = state, terminal = term)

private fun ParseStack.findReduction(
    state: Int,
    shifts: Int,
    seen: MutableSet<Int>,
): Int? {
    if (!seen.add(state)) return null
    return grammar.allActions(state).firstNotNullOfOrNull { action ->
        val depth = action.depth - shifts
        when {
            action.isStay || action.isGoto -> null
            !action.isReduction -> findReduction(state = action, shifts = shifts + 1, seen = seen)
            depth > 1 && canReduce(depth = depth, term = action.value) -> reduction(term = action.value, depth = depth)
            else -> null
        }
    }
}

private fun ParseStack.canReduce(
    depth: Int,
    term: Int,
): Boolean {
    val before = states.getOrNull(states.size - 1 - depth)
    return before != null && grammar.canReduce(state = before, term = term)
}
