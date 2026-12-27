package org.dr460nf1r3.dragoneye.feature.dashboards.variable

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionText
import org.dr460nf1r3.dragoneye.feature.dashboards.R

internal val Variable.title: String get() = label?.takeIf { it.isNotBlank() } ?: name

/** A saved value that the query no longer gives is still in the list, because the panels use it. */
internal val ResolvedVariable.choices: List<VariableOption>
    get() = (chosen + options).distinctBy { it.value }.sortedBy { option -> options.indexOf(option) }

@Composable
internal fun ResolvedVariable.text(): String {
    val title = variable.title
    return if (variable is Variable.Unsupported) {
        stringResource(R.string.dashboards_variable_unsupported, title)
    } else {
        stringResource(R.string.dashboards_name_and_value, title, valueText())
    }
}

@Composable
@ReadOnlyComposable
private fun ResolvedVariable.valueText(): String =
    when {
        value == VariableValue.All -> stringResource(R.string.dashboards_all)
        chosen.isEmpty() -> stringResource(R.string.dashboards_none)
        else -> chosen.selectionText().ifEmpty { stringResource(R.string.dashboards_none) }
    }
