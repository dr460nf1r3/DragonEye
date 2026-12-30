package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits.Place
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val SHOWN_VALUES = 2

internal val Variable.title: String get() = label?.takeIf { it.isNotBlank() } ?: name

/** The text of the button. The label is only there if the value says too little without it, or if there is space. */
@Composable
@ReadOnlyComposable
internal fun VariableSummary.text(): String {
    val hasSpace = others == 0 && main.variable.traits.place != Place.CHIP_WITHOUT_LABEL
    val isFilter = main.variable is Variable.Filters
    val value = main.shortText(isAlone = others == 0)
    return if (main.isClear(isAlone = others == 0) && (isFilter || !hasSpace)) value else main.named(value)
}

/** A reader of the screen always needs the label, also if Grafana leaves it out. */
@Composable
@ReadOnlyComposable
internal fun VariableSummary.spoken(): String {
    val value = main.named(main.shortText(isAlone = others == 0))
    if (others == 0) return value
    val more = LocalResources.current.getQuantityString(R.plurals.variableview_more_variables, others, others)
    return "$value, $more"
}

@Composable
@ReadOnlyComposable
internal fun VariableSummary.othersText(): String =
    LocalResources.current.getQuantityString(R.plurals.variableview_and_more, others, others)

@Composable
@ReadOnlyComposable
private fun ResolvedVariable.named(value: String): String =
    stringResource(Icons.string.ui_name_and_value, variable.title, value)

// False for a text such as "All" or "3 values", which can belong to each variable.
private fun ResolvedVariable.isClear(isAlone: Boolean): Boolean =
    when (variable) {
        is Variable.Switch, is Variable.Unsupported -> {
            false
        }

        is Variable.Filters -> {
            if (filtered.filters.isEmpty()) filtered.groups.isNotEmpty() else filtered.filters.size == 1
        }

        is Variable.Query,
        is Variable.Custom,
        is Variable.Textbox,
        is Variable.DataSource,
        is Variable.Interval,
        is Variable.Constant,
        -> {
            value != VariableValue.All && chosen.any { it.text.isNotEmpty() } && (isAlone || !hasMany)
        }
    }

private val ResolvedVariable.hasMany: Boolean get() = value != VariableValue.All && chosen.size > SHOWN_VALUES

// The number of the other variables follows, and two numbers behind a value would be hard to tell apart.
@Composable
@ReadOnlyComposable
private fun ResolvedVariable.shortText(isAlone: Boolean): String {
    val filters = filtered.filters
    val resources = LocalResources.current
    return when {
        variable !is Variable.Filters && hasMany && !isAlone -> {
            resources.getQuantityString(R.plurals.variableview_values, chosen.size, chosen.size)
        }

        variable !is Variable.Filters -> {
            valueText()
        }

        filters.size > 1 -> {
            resources.getQuantityString(R.plurals.variableview_filters, filters.size, filters.size)
        }

        filters.size == 1 -> {
            filters.single().text()
        }

        filtered.groups.isNotEmpty() -> {
            groupText()
        }

        else -> {
            stringResource(R.string.variableview_none)
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun ResolvedVariable.valueText(): String =
    when {
        variable is Variable.Unsupported -> stringResource(R.string.variableview_not_supported)
        variable is Variable.Switch -> stringResource(if (isOn) R.string.variableview_on else R.string.variableview_off)
        value == VariableValue.All -> stringResource(R.string.variableview_all)
        else -> chosen.map { it.text }.short().ifEmpty { stringResource(R.string.variableview_none) }
    }

@Composable
@ReadOnlyComposable
internal fun ResolvedVariable.groupsText(): String =
    filtered.groups.short().ifEmpty { stringResource(R.string.variableview_none) }

@Composable
@ReadOnlyComposable
private fun ResolvedVariable.groupText(): String =
    stringResource(
        Icons.string.ui_name_and_value,
        stringResource(R.string.variableview_group_by),
        groupsText(),
    )

/** The filter in the form that a query has. */
@Composable
@ReadOnlyComposable
internal fun LabelFilter.text(): String {
    val shown = if (isMatchAll) stringResource(R.string.variableview_all) else values.short()
    return "$label ${operator.sign.removeSuffix("|")} $shown"
}

/** The first values and the number of the others. */
internal fun List<String>.short(): String {
    val more = size - SHOWN_VALUES
    return take(SHOWN_VALUES).joinToString(", ") + if (more > 0) " +$more" else ""
}
