package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.CurrentValues
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.decode
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.zoneNamed

private const val VARIABLE_PREFIX = "var-"

/** What a link gives to the dashboard that it opens. Null for the parts that the link does not have. */
internal fun startWith(
    window: TimeWindow?,
    variables: CurrentValues?,
): DashboardStart {
    val values = variables?.inLinks().orEmpty()
    return DashboardStart(window = window, selection = VariableSelection(values, fromLink = values.keys))
}

/** What the [query] of an address says about the time and the variables. */
internal fun startOf(query: String): DashboardStart {
    val parameters = parametersIn(query)
    val from = parameters["from"]?.first()
    val to = parameters["to"]?.first()
    val values =
        parameters
            .filterKeys { it.startsWith(VARIABLE_PREFIX) && it != VARIABLE_PREFIX }
            .entries
            .associate { (name, values) -> name.removePrefix(VARIABLE_PREFIX) to valueOf(values) }
    return DashboardStart(
        window = if (from.isNullOrEmpty() || to.isNullOrEmpty()) null else TimeWindow(from = from, to = to),
        selection = VariableSelection(values, fromLink = values.keys),
        timeZone = parameters["timezone"]?.run { zoneNamed(first()) },
    )
}

internal fun parametersIn(query: String): Map<String, List<String>> =
    query
        .split('&')
        .groupBy(
            keySelector = { decode(it.substringBefore('=')) },
            valueTransform = { decode(it.substringAfter('=', missingDelimiterValue = "")) },
        )

// A selection without a value is `var-job=` in an address. Only the variable knows if a name means all options.
private fun valueOf(values: List<String>): VariableValue =
    VariableValue.Chosen(
        values.filter { it.isNotEmpty() || values.size > 1 }.map { VariableOption(text = it, value = it) },
    )
