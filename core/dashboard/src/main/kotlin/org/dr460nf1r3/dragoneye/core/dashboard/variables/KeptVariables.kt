package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/**
 * The variables whose options stay valid after a change. Another time only loads the ones that the dashboard refreshes
 * with the time, and another value only loads the ones that use it.
 * Ported from `packages/scenes/src/variables/sets/SceneVariableSet.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal class KeptVariables(
    private val earlier: EarlierResolution?,
    private val selection: VariableSelection,
    private val window: TimeWindow,
) {
    private val before = earlier?.run { resolved.variables.associateBy { it.variable.name } }.orEmpty()
    private val chosenBefore = earlier?.run { selection.values }.orEmpty()

    /** The value that a link or the saved choices give to the [variable] when the dashboard opens. */
    fun firstChoice(variable: Variable): VariableValue? = if (earlier == null) selection.values[variable.name] else null

    /** Null if the [variable] must load, or if it has no options. The [used] are the values that its query has now. */
    fun find(
        variable: Variable,
        used: Map<String, ResolvedVariable?>,
    ): ResolvedVariable? {
        val isFixed = variable !is Variable.Textbox && !isTimeRefreshed(variable)
        val kept = before[variable.name]?.takeIf { isFixed && it.variable == variable }
        val hasOtherValues = used.any { (name, now) -> now?.content() != before[name]?.content() }
        return if (kept == null || hasOtherValues) null else withSelection(kept)
    }

    private fun isTimeRefreshed(variable: Variable) =
        variable is Variable.Query && variable.hasTimeRefresh && window != earlier?.window

    private fun withSelection(kept: ResolvedVariable): ResolvedVariable? {
        val name = kept.variable.name
        val chosen = selection.values[name]
        return if (chosen == chosenBefore[name]) {
            kept
        } else {
            chosen?.let { kept.copy(value = Offer(kept.options).accept(kept.variable, it)) }
        }
    }
}

// The options are a part of the value of "All".
private fun ResolvedVariable.content() = value to options.takeIf { value == VariableValue.All }
