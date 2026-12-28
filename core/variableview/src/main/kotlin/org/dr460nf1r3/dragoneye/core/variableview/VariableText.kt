package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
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

/** The text of a chip. Grafana can leave out the label, but a reader of the screen still needs it. */
@Composable
@ReadOnlyComposable
internal fun ResolvedVariable.text(isSpoken: Boolean = false): String =
    if (variable.traits.place == Place.CHIP_WITHOUT_LABEL && !isSpoken) {
        valueText()
    } else {
        stringResource(Icons.string.ui_name_and_value, variable.title, valueText())
    }

@Composable
@ReadOnlyComposable
internal fun ResolvedVariable.valueText(): String =
    when {
        variable is Variable.Unsupported -> stringResource(R.string.variableview_not_supported)
        value == VariableValue.All -> stringResource(R.string.variableview_all)
        else -> chosen.map { it.text }.short().ifEmpty { stringResource(R.string.variableview_none) }
    }

/** The chip of a group-by. */
@Composable
@ReadOnlyComposable
internal fun ResolvedVariable.groupText(): String =
    stringResource(
        Icons.string.ui_name_and_value,
        stringResource(R.string.variableview_group_by),
        filtered.groups.short().ifEmpty { stringResource(R.string.variableview_none) },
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
