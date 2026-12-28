package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption

/**
 * The regular expression of a variable, which selects options and can cut a part out of them.
 *
 * Ported from public/app/features/variables/query/reducer.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class OptionFilter private constructor(
    private val expression: DashboardRegex,
) {
    fun accepts(text: String): Boolean = expression.regex.containsMatchIn(text)

    fun optionsIn(text: String): List<VariableOption> {
        val matches = matchesIn(text)
        val value = matches.firstNotNullOfOrNull { named("value", it) }
        val label = matches.firstNotNullOfOrNull { named("text", it) }
        val parts = matches.mapNotNull { match -> match.groups.drop(1).firstOrNull() }.map { optionOf(it.value) }
        return when {
            matches.isEmpty() -> emptyList()
            label != null -> listOf(VariableOption(text = label, value = value ?: label))
            value != null -> listOf(optionOf(value))
            else -> parts.ifEmpty { listOf(optionOf(text)) }
        }
    }

    // An empty match is the last one in Grafana, because its search would find the same place again.
    private fun matchesIn(text: String): List<MatchResult> {
        val all = expression.regex.findAll(text)
        val matches = if (expression.isGlobal) all.toList() else all.take(1).toList()
        val firstEmpty = matches.indexOfFirst { it.value.isEmpty() }
        return if (firstEmpty < 0) matches else matches.take(firstEmpty + 1)
    }

    // The text of a group can also be escaped in the expression, so only the match knows if the group exists.
    private fun named(
        name: String,
        match: MatchResult,
    ): String? =
        try {
            match.groups[name]?.run { value.ifEmpty { null } }
        } catch (_: IllegalArgumentException) {
            null
        }

    companion object {
        /** Null if [text] is not a regular expression. */
        fun parse(text: String): OptionFilter? = DashboardRegex.parse(text)?.let(::OptionFilter)
    }
}
