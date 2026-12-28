package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/** The saved filters and groups of an ad hoc variable. One that Grafana would ignore is left out. */
internal fun filteredBy(variable: JsonObject): VariableValue.Filtered {
    val (groups, filters) = variable.groups("filters").partition { it.text("operator") == GROUP_OPERATOR }
    return VariableValue.Filtered(
        filters = filters.mapNotNull(::labelFilter),
        groups = groups.mapNotNull { it.filledText("key") }.distinct(),
    )
}

/** The filters that the user does not see. */
internal fun baseFilters(variable: JsonObject): List<LabelFilter> =
    variable.groups("baseFilters").mapNotNull(::labelFilter)

/** Null if the user can select each label of the queries. */
internal fun labelsToFilter(variable: JsonObject): List<String>? =
    variable
        .groups("defaultKeys")
        .mapNotNull { it.filledText("value") ?: it.filledText("text") }
        .takeIf { it.isNotEmpty() }

private fun labelFilter(filter: JsonObject): LabelFilter? =
    LabelFilter.Operator.entries.find { it.sign == filter.text("operator") }?.let { operator ->
        val values = if (operator.hasManyValues) filter.texts("values") else emptyList()
        LabelFilter(
            label = filter.text("key").orEmpty(),
            operator = operator,
            values = values.ifEmpty { listOf(filter.text("value").orEmpty()) },
        ).takeIf { it.isComplete }
    }
