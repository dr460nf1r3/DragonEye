package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.execution.usedNames
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.optionsOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.ConditionCheck.ConditionValues

/** One copy of a row with everything that its panels can use. */
internal class Place(
    val copy: RepeatCopy,
    val variables: List<ResolvedVariable>,
    /** True if the number of copies can still change. */
    val isWaiting: Boolean,
    /** The row in the dashboard, without its repeats. Null for the dashboard itself. */
    val row: Row? = null,
    val parent: Place? = null,
) {
    val key: SectionKey? = row?.let(copy::keyOf)

    private val byName = variables.associateBy { it.variable.name }

    /** The next row around the panels that has variables. */
    fun ownerKey(): SectionKey? = if (row?.variables.isNullOrEmpty()) parent?.ownerKey() else key

    fun isLoading(name: String): Boolean = byName[name]?.isLoading == true

    fun isWaitedBy(panel: Panel): Boolean = panel.usedNames(variables).any(::isLoading)

    /** The values for the condition of this row, or of a panel in it whose repeats have the [scope]. */
    fun conditionValues(scope: VariableSelection = copy.scope): ConditionValues =
        ConditionValues { name ->
            byName[name]?.takeIf { !it.isLoading }?.let { resolved ->
                val value = scope.values[name] ?: resolved.value
                ConditionValues.Value(
                    texts =
                        if (value is VariableValue.Filtered) {
                            listOf(resolved.expression)
                        } else {
                            resolved.optionsOf(value).map { it.value }.ifEmpty { listOf("") }
                        },
                    isAll = value == VariableValue.All,
                )
            }
        }
}
