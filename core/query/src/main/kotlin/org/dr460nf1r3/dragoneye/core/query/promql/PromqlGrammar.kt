package org.dr460nf1r3.dragoneye.core.query.promql

import org.dr460nf1r3.dragoneye.core.query.lezer.Grammar
import org.dr460nf1r3.dragoneye.core.query.lezer.Parse
import org.dr460nf1r3.dragoneye.core.query.lezer.Specializer
import org.dr460nf1r3.dragoneye.core.query.lezer.SyntaxNode
import org.dr460nf1r3.dragoneye.core.query.lezer.canShift

private const val REPETITIONS = 3
private const val TOKEN_GROUPS = 3

// These tokens are not nodes, so the generator gives them a number after the last node.
private const val INF = 181
private const val NAN = 182
private const val FIRST_FUNCTION = 193

/**
 * The language of Prometheus. The words are ported from `src/tokens.js` of `@prometheus-io/lezer-promql` 0.313.3
 * (Apache-2.0).
 */
internal object PromqlGrammar {
    private val nodeNames = PromqlTables.NODE_NAMES.split(" ")

    private val keywords =
        mapOf(
            "inf" to INF,
            "nan" to NAN,
            "bool" to node("Bool"),
            "ignoring" to node("Ignoring"),
            "on" to node("On"),
            "group_left" to node("GroupLeft"),
            "group_right" to node("GroupRight"),
            "offset" to node("Offset"),
        )

    // A metric can also have these names. They are keywords only where the grammar has a place for one.
    private val contextualKeywords =
        mapOf(
            "avg" to node("Avg"),
            "atan2" to node("Atan2"),
            "bottomk" to node("Bottomk"),
            "count" to node("Count"),
            "count_values" to node("CountValues"),
            "group" to node("Group"),
            "max" to node("Max"),
            "min" to node("Min"),
            "quantile" to node("Quantile"),
            "limitk" to node("LimitK"),
            "limit_ratio" to node("LimitRatio"),
            "stddev" to node("Stddev"),
            "stdvar" to node("Stdvar"),
            "sum" to node("Sum"),
            "topk" to node("Topk"),
            "by" to node("By"),
            "without" to node("Without"),
            "and" to node("And"),
            "or" to node("Or"),
            "unless" to node("Unless"),
            "smoothed" to node("Smoothed"),
            "anchored" to node("Anchored"),
            "fill" to node("Fill"),
            "fill_left" to node("FillLeft"),
            "fill_right" to node("FillRight"),
        )

    private val functions =
        PromqlTables.FUNCTIONS
            .split(" ")
            .mapIndexed { index, name -> name to FIRST_FUNCTION + index }
            .toMap()

    private val grammar =
        Grammar(
            Grammar.Tables(
                nodeNames = PromqlTables.NODE_NAMES,
                repeatNodeCount = REPETITIONS,
                topTerm = node("PromQL"),
                wordNode = "Identifier",
                tokenGroups = TOKEN_GROUPS,
                states = PromqlTables.STATES,
                stateData = PromqlTables.STATE_DATA,
                goto = PromqlTables.GOTO,
                tokenData = PromqlTables.TOKEN_DATA,
            ),
            listOf(
                Specializer { word, _ ->
                    keywords[word.lowercase()]?.let { Specializer.Meaning(it, isAlternative = false) }
                },
                Specializer { word, stack ->
                    contextualTerms(word).firstOrNull(stack::canShift)?.let {
                        Specializer.Meaning(it, isAlternative = true)
                    }
                },
                Specializer { word, _ -> functions[word]?.let { Specializer.Meaning(it, isAlternative = true) } },
            ),
        )

    fun parse(text: String): SyntaxNode = Parse(grammar, text).tree()

    private fun contextualTerms(word: String): List<Int> {
        val name = word.lowercase()
        return listOfNotNull(
            node("StartFn").takeIf { word == "start" },
            node("EndFn").takeIf { word == "end" },
            node("AtStart").takeIf { name == "start" },
            node("AtEnd").takeIf { name == "end" },
            contextualKeywords[name],
        )
    }

    private fun node(name: String) = nodeNames.indexOf(name)
}
