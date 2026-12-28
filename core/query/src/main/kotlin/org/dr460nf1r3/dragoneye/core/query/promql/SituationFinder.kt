package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

private const val ERROR = SyntaxNode.ERROR_NAME

/**
 * Finds out what the query needs at the cursor.
 * Ported from `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts`
 * of the Prometheus plugin 13.2.5 of Grafana (AGPL-3.0-only).
 */
internal object SituationFinder {
    private val afterSpace = Regex("""[ \t\r\n]+([a-z]*)$""")

    // The names of the node at the cursor and of the nodes around it. The first one that fits counts.
    private val places: List<Pair<List<String>, (Cursor) -> Situation?>> =
        listOf(
            listOf(NodeName.BRACES, NodeName.SELECTOR) to ::labelNames,
            listOf(NodeName.TEXT, NodeName.QUOTED_LABEL, NodeName.BRACES, NodeName.SELECTOR) to ::quotedLabelName,
            listOf(NodeName.QUERY) to { Situation.AtRoot },
            listOf(NodeName.IDENTIFIER, NodeName.SELECTOR, NodeName.QUERY) to { Situation.AtRoot },
            listOf(NodeName.FUNCTION_BODY) to { Situation.InFunction },
            listOf(NodeName.TEXT, NodeName.MATCHER) to { labelValues(it, NodeName.LABEL) },
            listOf(NodeName.TEXT, NodeName.QUOTED_MATCHER) to { labelValues(it, NodeName.QUOTED_LABEL) },
            listOf(ERROR, "BinaryExpr", NodeName.QUERY) to { Situation.AtRoot },
            listOf(ERROR, NodeName.MATCHER) to { labelValues(it, NodeName.LABEL) },
            listOf(ERROR, NodeName.QUOTED_MATCHER) to { labelValues(it, NodeName.QUOTED_LABEL) },
            listOf(ERROR, "NumberDurationLiteralInDurationContext", NodeName.RANGE) to { Situation.InDuration },
            listOf("GroupingLabels") to ::grouping,
        )

    /** Null if nothing fits there. */
    fun find(
        query: String,
        cursor: Int,
    ): Situation? =
        if (query.isEmpty()) Situation.Empty else afterSelector(query.take(cursor)) ?: atCursor(query, cursor)

    /** The node at the cursor. A place with an error tells more than the node around it. */
    fun nodeAt(
        query: String,
        cursor: Int,
    ): SyntaxNode {
        val tree = PromqlGrammar.parse(query)
        val node = tree.deepestAt(cursor)
        return tree
            .preorder()
            .dropWhile { it !== node }
            .firstOrNull { it.isError && it.start == cursor && it.end == cursor }
            ?: node
    }

    private fun atCursor(
        query: String,
        cursor: Int,
    ): Situation? {
        val node = nodeAt(query, cursor)
        val path = generateSequence(node) { it.parent }.map { it.name }.toList()
        val place = places.firstOrNull { (names, _) -> path.take(names.size) == names }
        val position = Cursor(node, query, cursor)
        return startedLabelName(position) ?: place?.let { (_, create) -> create(position) }
    }

    // A name without an operator. Grafana has no such place, because its editor asks before the first letter.
    private fun startedLabelName(cursor: Cursor): Situation? {
        val (node, query, position) = cursor
        val braces = generateSequence(node) { it.parent }.firstOrNull { it.name == NodeName.BRACES }
        val isStarted =
            braces?.children.orEmpty().any { matcher ->
                val name = matcher.first(NodeName.LABEL)
                name != null && position in name.start..name.end && matcher.child("MatchOp") == null
            }
        return if (braces != null && isStarted) {
            Situation.LabelNames(metricOf(braces, query), labelsIn(braces, query))
        } else {
            null
        }
    }

    // A new label needs a comma after the one before it.
    private fun labelNames(cursor: Cursor): Situation? {
        val (braces, query, position) = cursor
        val before = listOfNotNull(braces.first(NodeName.MATCHER), braces.first(NodeName.QUOTED_LABEL))
        val hasComma = before.all { it.end < position && ',' in query.substring(it.end until position) }
        return if (hasComma) Situation.LabelNames(metricOf(braces, query), labelsIn(braces, query)) else null
    }

    private fun quotedLabelName(cursor: Cursor): Situation {
        val braces = cursor.node.parent?.parent
        return Situation.LabelNames(metricOf(braces, cursor.query), others = emptyList(), isQuoted = true)
    }

    private fun labelValues(
        cursor: Cursor,
        nameKind: String,
    ): Situation? {
        val (node, query) = cursor
        val matcher = node.parent
        val label = matcher?.first(nameKind)?.textIn(query)
        val braces = matcher?.parent(NodeName.BRACES)
        return if (label == null || braces == null) {
            null
        } else {
            Situation.LabelValues(
                metric = metricOf(braces, query),
                label = label,
                others = labelsIn(braces, query).filter { it.name != label },
                isQuoted = !node.isError,
            )
        }
    }

    private fun grouping(cursor: Cursor): Situation? {
        val aggregation = cursor.node.parent("AggregateModifier")?.parent("AggregateExpr")
        return aggregation
            ?.child(NodeName.FUNCTION_BODY)
            ?.let { metricIn(it, cursor.query) }
            ?.let(Situation::Grouping)
    }

    private fun afterSelector(before: String): Situation? {
        val word = afterSpace.find(before) ?: return null
        val selector = numbersForVariables(before.take(word.range.first))
        val modifiers =
            PromqlGrammar
                .parse(selector)
                .preorder()
                .filter { node -> node.end == selector.length && node.preorder().none { it.isError } }
                .mapNotNull { modifiersOf(it, selector) }
                .lastOrNull()
                .orEmpty()
        return if (modifiers.isEmpty()) null else Situation.AfterSelector(modifiers)
    }

    private fun modifiersOf(
        node: SyntaxNode,
        query: String,
    ): List<RangeModifier>? =
        when {
            node.name == NodeName.RANGE && node.parent(NodeName.FUNCTION_BODY) != null -> {
                val function =
                    node.parent
                        ?.parent
                        ?.child("FunctionIdentifier")
                        ?.textIn(query)
                RangeModifier.entries.filter { function in it.functions }
            }

            node.name == NodeName.SELECTOR && node.parent(NodeName.QUERY) != null -> {
                listOf(RangeModifier.SMOOTHED)
            }

            else -> {
                null
            }
        }

    private data class Cursor(
        val node: SyntaxNode,
        val query: String,
        val position: Int,
    )
}
