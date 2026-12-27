package org.dr460nf1r3.dragoneye.core.query.lezer

/** A part of the text from [start] to [end]. The end is not in the part. */
internal class SyntaxNode private constructor(
    val name: String,
    val start: Int,
    val end: Int,
    val parent: SyntaxNode?,
) {
    private val reversed = mutableListOf<SyntaxNode>()

    val children: List<SyntaxNode>
        get() = reversed.asReversed()
    val isError: Boolean
        get() = name == ERROR_NAME

    /** This node and all nodes in it, each one before its children. */
    fun preorder(): Sequence<SyntaxNode> =
        sequence {
            yield(this@SyntaxNode)
            children.forEach { yieldAll(it.preorder()) }
        }

    /** The smallest node with the [position] between its borders. A position on the border is not in the node. */
    fun deepestAt(position: Int): SyntaxNode =
        generateSequence(this) { node -> node.children.firstOrNull { it.start < position && position < it.end } }.last()

    override fun toString(): String =
        if (reversed.isEmpty()) name else children.joinToString(",", prefix = "$name(", postfix = ")")

    companion object {
        const val ERROR_NAME: String = "⚠"

        /** The records have the last node first, and each one before its children. A repetition is not a node. */
        fun from(
            grammar: Grammar,
            length: Int,
            records: List<NodeBuffer.Record>,
        ): SyntaxNode {
            val root = SyntaxNode(name = grammar.nodeNames[grammar.topTerm], start = 0, end = length, parent = null)
            val open = ArrayDeque(listOf(root to records.size))
            records.forEachIndexed { index, record ->
                while (open.last().second <= index) open.removeLast()
                if (record.term < grammar.minRepeatTerm) {
                    val parent = open.last().first
                    val node =
                        SyntaxNode(
                            name = grammar.nodeNames[record.term],
                            start = record.start,
                            end = record.end,
                            parent = parent,
                        )
                    parent.reversed += node
                    open += node to index + record.size / RECORD
                }
            }
            return root
        }
    }
}
