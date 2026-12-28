package org.dr460nf1r3.dragoneye.core.logs.logql

import org.dr460nf1r3.dragoneye.core.lezer.Grammar
import org.dr460nf1r3.dragoneye.core.lezer.Specializer
import org.dr460nf1r3.dragoneye.core.lezer.SyntaxNode

private const val TOKEN_GROUPS = 2

/** The language of Loki. The words are ported from `src/tokens.js` of `@grafana/lezer-logql` 0.4.2 (Apache-2.0). */
internal object LogqlGrammar {
    private val nodeNames = LogqlTables.NODE_NAMES.split(" ")

    private val keywords =
        mapOf(
            "json" to node("Json"),
            "logfmt" to node("Logfmt"),
            "unpack" to node("Unpack"),
            "pattern" to node("Pattern"),
            "regexp" to node("Regexp"),
            "label_format" to node("LabelFormat"),
            "line_format" to node("LineFormat"),
            "label_replace" to node("LabelReplace"),
            "vector" to node("Vector"),
            "offset" to node("Offset"),
            "bool" to node("Bool"),
            "on" to node("On"),
            "ignoring" to node("Ignoring"),
            "group_left" to node("GroupLeft"),
            "group_right" to node("GroupRight"),
            "unwrap" to node("Unwrap"),
            "decolorize" to node("Decolorize"),
            "drop" to node("Drop"),
            "keep" to node("Keep"),
        )

    // A label can also have these names.
    private val contextualKeywords =
        mapOf(
            "by" to node("By"),
            "without" to node("Without"),
            "and" to node("And"),
            "or" to node("Or"),
            "unless" to node("Unless"),
            "sum" to node("Sum"),
            "avg" to node("Avg"),
            "count" to node("Count"),
            "max" to node("Max"),
            "min" to node("Min"),
            "stddev" to node("Stddev"),
            "stdvar" to node("Stdvar"),
            "bottomk" to node("Bottomk"),
            "topk" to node("Topk"),
            "sort" to node("Sort"),
            "sort_desc" to node("Sort_Desc"),
            "approx_topk" to node("Approx_Topk"),
        )

    private val words =
        LogqlTables.WORDS.split(" ").associate { entry ->
            val (word, value) = entry.split(":")
            word to Specializer.Meaning(value.toInt() shr 1, isAlternative = value.toInt() and 1 != 0)
        }

    private val grammar =
        Grammar(
            Grammar.Tables(
                nodeNames = LogqlTables.NODE_NAMES,
                repeatNodeCount = 0,
                topTerm = node("LogQL"),
                wordNode = "Identifier",
                tokenGroups = TOKEN_GROUPS,
                states = LogqlTables.STATES,
                stateData = LogqlTables.STATE_DATA,
                goto = LogqlTables.GOTO,
                tokenData = LogqlTables.TOKEN_DATA,
            ),
            listOf(
                Specializer { word, _ -> meaning(keywords[word.lowercase()], isAlternative = false) },
                Specializer { word, _ -> meaning(contextualKeywords[word.lowercase()], isAlternative = true) },
                Specializer { word, _ -> words[word] },
            ),
        )

    fun parse(text: String): SyntaxNode = grammar.parse(text)

    private fun meaning(
        term: Int?,
        isAlternative: Boolean,
    ) = term?.let { Specializer.Meaning(it, isAlternative) }

    private fun node(name: String) = nodeNames.indexOf(name)
}
