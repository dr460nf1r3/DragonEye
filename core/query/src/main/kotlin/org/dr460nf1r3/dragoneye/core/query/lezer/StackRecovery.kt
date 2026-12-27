package org.dr460nf1r3.dragoneye.core.query.lezer

private const val DELETE_COST = 190
private const val INSERT_COST = 200
private const val REDUCE_COST = 100

// The changes that let a stack go on after an error. Ported from `src/stack.ts` of `@lezer/lr` 1.4.10 (MIT).

/** Leaves out the token as an error. */
internal fun ParseStack.delete(token: ParseStack.Token) {
    storeError(token.end, node = token.term.takeIf { it != ERROR && it <= grammar.maxNode })
    skipTo(end = token.end, cost = DELETE_COST)
}

/** Goes on as if the text had the token that leads to the [next] state. */
internal fun ParseStack.insertedBefore(next: Int): ParseStack {
    val copy = split()
    copy.push(next = next, start = position)
    copy.storeError(position)
    copy.skipTo(end = position, cost = INSERT_COST)
    return copy
}

/** Ends a node before it is complete. False if there is none to end. */
internal fun ParseStack.forceReduction(): Boolean {
    val action = forcedReduction() ?: return false
    val isPlanned = grammar.slot(state, Grammar.Slot.FORCED_REDUCE) in grammar.allActions(state)
    if (!isPlanned) storeError(position)
    skipTo(end = position, cost = if (isPlanned) 0 else REDUCE_COST)
    reduce(action)
    return true
}

/** Ends all nodes at the end of the text. */
internal fun ParseStack.forceAll(): ParseStack {
    var hasNode = true
    while (hasNode && !grammar.hasFlag(state, Grammar.StateFlag.ACCEPTING)) {
        hasNode = forceReduction()
        if (!hasNode) storeError(position)
    }
    return this
}
