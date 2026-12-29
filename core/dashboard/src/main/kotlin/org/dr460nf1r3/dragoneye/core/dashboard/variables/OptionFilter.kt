package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget

/**
 * The regular expression of a variable, which selects options and can cut a part out of them.
 *
 * Ported from public/app/features/variables/query/reducer.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal class OptionFilter private constructor(
    private val expression: DashboardRegex,
    private val steps: StepBudget,
) {
    fun accepts(text: String): Boolean {
        steps.allow(text)
        return expression.finds(text)
    }

    /** Reads the text of each option if [isText] is true, and otherwise its value. */
    fun optionsIn(
        options: List<VariableOption>,
        isText: Boolean,
    ): List<VariableOption> = options.flatMap { optionsIn(it, if (isText) it.text else it.value) }

    private fun optionsIn(
        option: VariableOption,
        text: String,
    ): List<VariableOption> {
        val matches = matchesIn(text)
        val value = matches.firstNotNullOfOrNull { it.filled("value") }
        val label = matches.firstNotNullOfOrNull { it.filled("text") }
        val parts = matches.mapNotNull { match -> match.groups.drop(1).firstOrNull() }.map(::optionOf)
        return when {
            matches.isEmpty() -> emptyList()
            label != null -> listOf(option.copy(text = label, value = value ?: label))
            value != null -> listOf(option.copy(text = value, value = value))
            parts.size == 1 -> parts.map { it.copy(fields = option.fields) }
            else -> parts.ifEmpty { listOf(option) }
        }
    }

    // An empty match is the last one in Grafana, because its search would find the same place again.
    private fun matchesIn(text: String): List<RegexMatch> {
        steps.allow(text)
        val all = expression.findAll(text)
        val matches = if (expression.isGlobal) all.toList() else all.take(1).toList()
        val firstEmpty = matches.indexOfFirst { it.value.isEmpty() }
        return if (firstEmpty < 0) matches else matches.take(firstEmpty + 1)
    }

    private fun RegexMatch.filled(group: String): String? = named[group]?.ifEmpty { null }

    companion object {
        /** Null if [text] is not a regular expression. */
        fun parse(
            text: String,
            steps: StepBudget,
        ): OptionFilter? = DashboardRegex.parse(text, steps)?.let { OptionFilter(it, steps) }
    }
}
