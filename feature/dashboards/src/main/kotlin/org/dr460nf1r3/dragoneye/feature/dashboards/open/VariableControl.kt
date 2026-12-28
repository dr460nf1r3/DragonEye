package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.dashboard.VariableEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.variableview.EditorLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup

/** Changes the values of the variables of one [dashboard], and finds what the user can choose. */
internal class VariableControl(
    private val dashboard: OpenDashboard,
    private val kept: KeptChoices,
    editor: VariableEditor,
    private val scope: CoroutineScope,
    private val onRetry: () -> Unit,
) : VariableLookup by EditorLookup(editor, view = { dashboard.shown?.toView() }) {
    /** The app also has the value the next time. */
    fun choose(
        key: VariableKey,
        value: VariableValue,
    ) {
        val filters = dashboard.shown?.variable(key)?.variable as? Variable.Filters
        dashboard.change { choices ->
            choices.copy(selection = choices.selection.with(key, value, oldName = filters?.oldGroupName))
        }
        store { ready -> kept.keep(ready.profile.id, ready.resolved.dashboard, dashboard.choices.value.selection) }
    }

    /** Goes back to the values that the dashboard has in Grafana. */
    fun reset() {
        dashboard.change { it.copy(selection = VariableSelection()) }
        store { ready -> kept.forget(ready.profile.id, ready.resolved.dashboard) }
    }

    /** Asks again for the options that did not load. */
    fun retry() = onRetry()

    // The user can leave the dashboard at once after a choice, which must not lose it.
    private fun store(change: suspend (LoadedDashboard.Ready) -> Unit) {
        val ready = dashboard.shown ?: return
        scope.launch { withContext(NonCancellable) { change(ready) } }
    }
}

internal fun LoadedDashboard.Ready.toView() = toView(widths = emptyMap(), refresh = null)

internal fun LoadedDashboard.Ready.variable(key: VariableKey) =
    (if (key.section == null) resolved.variables else resolved.sections[key.section])
        ?.find { it.variable.name == key.name }

// An old link can have the groups of a filter under another name, and the change of the user replaces them too.
internal fun VariableSelection.with(
    key: VariableKey,
    value: VariableValue,
    oldName: String?,
): VariableSelection {
    val section = key.section
    return if (section == null) {
        copy(values = values.with(key.name, value, oldName))
    } else {
        copy(sections = sections + (section to sections[section].orEmpty().with(key.name, value, oldName)))
    }
}

private fun Map<String, VariableValue>.with(
    name: String,
    value: VariableValue,
    oldName: String?,
): Map<String, VariableValue> = (if (oldName == null) this else this - oldName) + (name to value)
