package org.dr460nf1r3.dragoneye.core.query.lezer

/**
 * One way to read the text up to [position]. The parser follows more than one if the text allows it.
 * Ported from `src/stack.ts` of `@lezer/lr` 1.4.10 (MIT).
 */
internal class ParseStack private constructor(
    val grammar: Grammar,
    private val frames: MutableList<Frame>,
    private var buffer: NodeBuffer,
    state: Int,
) {
    var state: Int = state
        private set

    /** The end of the last token that is part of a node. */
    var reducedTo: Int = 0
        private set
    var position: Int = 0
        private set
    var score: Int = 0
        private set

    val nodeCount: Int
        get() = buffer.size

    /** The states that wait for a node, and the present one at the end. */
    val states: List<Int>
        get() = frames.map { it.state } + state

    constructor(grammar: Grammar) : this(
        grammar = grammar,
        frames = mutableListOf(),
        buffer = NodeBuffer(base = 0, previous = null),
        state = 0,
    )

    fun records(): Sequence<NodeBuffer.Record> = buffer.records()

    fun apply(
        action: Int,
        token: Token,
        start: Int,
    ) {
        if (action.isReduction) reduce(action) else shift(action, token, start)
    }

    fun reduce(action: Int) {
        if (action.depth == 0) reduceNothing(action.value) else reduceFrames(action)
    }

    /** Gives a copy that can go another way. */
    fun split(): ParseStack {
        val copy =
            ParseStack(
                grammar = grammar,
                frames = frames.toMutableList(),
                buffer = buffer.fork(reducedTo),
                state = state,
            )
        copy.reducedTo = reducedTo
        copy.position = position
        copy.score = score
        return copy
    }

    /** Goes to the [next] state, and the node of the present one starts at [start]. */
    fun push(
        next: Int,
        start: Int,
    ) {
        frames += Frame(state = state, start = start, nodes = buffer.end)
        state = next
    }

    /** Goes back to the first state and keeps the nodes. */
    fun restart() {
        storeError(position)
        state = frames.first().state
        frames.clear()
    }

    /** Goes on at the position [end] after a change of the text that costs [cost]. */
    fun skipTo(
        end: Int,
        cost: Int,
    ) {
        position = end
        reducedTo = end
        score -= cost
    }

    /** Stores the text up to [end] as an error. The error can have the node of the token in it. */
    fun storeError(
        end: Int,
        node: Int? = null,
    ) {
        if (node != null) buffer.append(term = node, start = position, end = end)
        val isInLastFrame = frames.isEmpty() || frames.last().nodes < buffer.end
        if (isInLastFrame && buffer.joinError(start = position, end = end)) return
        buffer.append(term = ERROR, start = position, end = end, size = if (node == null) RECORD else 2 * RECORD)
    }

    // A node without a token.
    private fun reduceNothing(term: Int) {
        val isNode = term < grammar.minRepeatTerm
        if (isNode && reducedTo < position) reducedTo = position
        push(next = grammar.goto(state = state, term = term), start = reducedTo)
        if (isNode) buffer.append(term = term, start = reducedTo, end = reducedTo)
    }

    private fun reduceFrames(action: Int) {
        val term = action.value
        val isNode = term < grammar.minRepeatTerm
        val stayed = if (action.isStay) 2 else 0
        val base = frames.size - (action.depth - 1) - stayed
        val first = frames.getOrNull(base - 1)
        val start = first?.start ?: 0
        if (isNode && start == reducedTo && reducedTo < position) reducedTo = position
        val count = buffer.end - (first?.nodes ?: 0)
        if (isNode || action.isRepeat) {
            val end = if (grammar.hasFlag(state, Grammar.StateFlag.SKIPPED)) position else reducedTo
            buffer.insert(NodeBuffer.Record(term = term, start = start, end = end, size = count + RECORD))
        }
        state = if (action.isStay) frames[base].state else grammar.goto(state = frames[base - 1].state, term = term)
        while (frames.size > base) frames.removeLast()
    }

    private fun shift(
        action: Int,
        token: Token,
        start: Int,
    ) {
        if (action.isGoto) {
            push(next = action.value, start = position)
            return
        }
        position = token.end
        if (!action.isStay) {
            val isSkipped = grammar.hasFlag(action, Grammar.StateFlag.SKIPPED)
            if (!isSkipped && (token.end > start || token.term <= grammar.maxNode)) reducedTo = token.end
            push(next = action, start = if (isSkipped) start else start.coerceAtMost(reducedTo))
        }
        if (token.term <= grammar.maxNode) buffer.append(term = token.term, start = start, end = token.end)
    }

    /** A state that waits for the node after it. The node starts at [start], after [nodes] numbers of the buffer. */
    data class Frame(
        val state: Int,
        val start: Int,
        val nodes: Int,
    )

    data class Token(
        val term: Int,
        val end: Int,
    )
}
