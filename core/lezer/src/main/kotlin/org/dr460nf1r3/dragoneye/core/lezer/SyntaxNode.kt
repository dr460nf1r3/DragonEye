package org.dr460nf1r3.dragoneye.core.lezer

/** A part of the text from [start] to [end]. The end is not in the part. */
public class SyntaxNode private constructor(
    public val name: String,
    public val start: Int,
    public val end: Int,
    public val parent: SyntaxNode?,
) {
    private val reversed = mutableListOf<SyntaxNode>()

    public val children: List<SyntaxNode>
        get() = reversed.asReversed()
    public val isError: Boolean
        get() = name == ERROR_NAME

    /** This node and all nodes in it, each one before its children. A deep tree needs no more of the call stack. */
    public fun preorder(): Sequence<SyntaxNode> =
        sequence {
            val open = ArrayDeque(listOf(this@SyntaxNode))
            while (open.isNotEmpty()) {
                val node = open.removeLast()
                yield(node)
                open += node.reversed
            }
        }

    /** The smallest node with the [position] between its borders. A position on the border is not in the node. */
    public fun deepestAt(position: Int): SyntaxNode =
        generateSequence(this) { node -> node.children.firstOrNull { it.start < position && position < it.end } }.last()

    public fun parent(name: String): SyntaxNode? = parent?.takeIf { it.name == name }

    /** The first child if it has this [name]. */
    public fun first(name: String): SyntaxNode? = children.firstOrNull()?.takeIf { it.name == name }

    /** The first one of the children with this [name]. */
    public fun child(name: String): SyntaxNode? = children.firstOrNull { it.name == name }

    /** The part of the [text] that this node is for. The node must come from the same text. */
    public fun textIn(text: String): String = text.substring(startIndex = start, endIndex = end)

    override fun toString(): String =
        if (reversed.isEmpty()) name else children.joinToString(",", prefix = "$name(", postfix = ")")

    public companion object {
        public const val ERROR_NAME: String = "⚠"

        /** The records have the last node first, and each one before its children. A repetition is not a node. */
        internal fun from(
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
