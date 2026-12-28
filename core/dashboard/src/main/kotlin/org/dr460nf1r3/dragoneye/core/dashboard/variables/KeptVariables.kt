package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.groupAddress
import org.dr460nf1r3.dragoneye.core.dashboard.model.EarlierResolution
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue

/**
 * The variables whose options stay valid after a change. Another time only loads the ones that the dashboard refreshes
 * with the time, and another value only loads the ones that use it. The [section] is null for the whole dashboard.
 * Ported from `packages/scenes/src/variables/sets/SceneVariableSet.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal class KeptVariables(
    private val earlier: EarlierResolution?,
    private val selection: VariableSelection,
    private val window: TimeWindow,
    private val section: SectionKey? = null,
) {
    private val before =
        earlier
            ?.run { if (section == null) resolved.variables else resolved.sections[section] }
            ?.associateBy { it.variable.name }
    private val chosen = selection.valuesIn(section)
    private val chosenBefore = earlier?.run { this.selection.valuesIn(section) }.orEmpty()

    /** The value that a link or the user gives to the variable with the [name]. */
    fun choiceOf(name: String): VariableValue? = chosen[name]

    /**
     * The value that the [variable] keeps if it is still an option. The one on the screen counts until the user
     * chooses another one, also if the dashboard has saved a different one.
     */
    fun wantedFor(variable: Variable): VariableValue? {
        val name = variable.name
        val onScreen = earlierOf(name)?.takeIf { !it.isLoading && it.variable == variable }?.value
        return onScreen?.takeIf { chosen[name] == chosenBefore[name] } ?: chosen[name] ?: variable.saved
    }

    /** The same for filters. An old link has the groups as the value of another variable. */
    fun choiceOf(filters: Variable.Filters): VariableValue? {
        val choice = chosen[filters.name]
        val groups = filters.oldGroupName?.let(chosen::get)
        return if (choice is VariableValue.Filtered || groups !is VariableValue.Chosen) {
            choice
        } else {
            val inLink = (choice as? VariableValue.Chosen)?.options.orEmpty()
            VariableValue.Chosen(inLink + groups.options.map { it.copy(value = groupAddress(it.value)) })
        }
    }

    /** The value of a link or of the user that counts at the first load, also if it is not an option. */
    fun firstChoice(name: String): VariableValue? =
        chosen[name].takeIf { earlierOf(name)?.isLoading != false && VariableKey(name, section) !in selection.kept }

    fun isLinked(name: String): Boolean = VariableKey(name, section) in selection.linked

    fun earlierOf(name: String): ResolvedVariable? = before?.get(name)

    /** Null if the [variable] must load, or if it has no options. The [used] are the values that its query has now. */
    fun find(
        variable: Variable,
        used: Map<String, ResolvedVariable?>,
    ): ResolvedVariable? {
        val hasOptions = variable !is Variable.Textbox && variable !is Variable.Filters
        val kept = earlierOf(variable.name)?.takeIf { it.variable == variable && it.problem == null && !it.isLoading }
        val hasOtherValues = used.any { (name, now) -> now?.content() != earlierOf(name)?.content() }
        val isKept = kept != null && hasOptions && !isTimeRefreshed(variable) && !hasOtherValues
        return if (isKept) withSelection(kept) else null
    }

    private fun isTimeRefreshed(variable: Variable) =
        variable is Variable.Query && variable.hasTimeRefresh && (window != earlier?.window || earlier.isRefresh)

    private fun withSelection(kept: ResolvedVariable): ResolvedVariable? {
        val name = kept.variable.name
        val wanted = chosen[name]
        return if (wanted == chosenBefore[name]) {
            kept
        } else {
            wanted?.let { kept.copy(value = Offer(kept.options).accept(kept.variable, it)) }
        }
    }
}

private fun VariableSelection.valuesIn(section: SectionKey?): Map<String, VariableValue> =
    if (section == null) values else sections[section].orEmpty()

/** What another variable or a panel gets from this one. The options are a part of the value of "All". */
internal fun ResolvedVariable.content(): Pair<VariableValue, List<Any>?> =
    value to options.takeIf { value == VariableValue.All }
