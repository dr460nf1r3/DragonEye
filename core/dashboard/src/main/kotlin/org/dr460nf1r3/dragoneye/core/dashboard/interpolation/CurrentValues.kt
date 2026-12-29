package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.offeredChoice
import org.dr460nf1r3.dragoneye.core.dashboard.time.AUTOMATIC_OPTION
import org.dr460nf1r3.dragoneye.core.dashboard.time.OLD_INTERVAL_NAME
import org.dr460nf1r3.dragoneye.core.dashboard.time.automaticLength

private const val ALL = "All"
private const val NONE = "None"

/** The values that the variables have in one place of a dashboard. The [scope] has the ones that a repeat fixes. */
internal class CurrentValues(
    private val all: List<ResolvedVariable>,
    private val scope: VariableSelection,
) {
    private val byName = all.associateBy { it.variable.name }

    operator fun contains(name: String): Boolean = name in byName

    fun find(name: String): ResolvedVariable? = byName[name]

    fun within(scope: VariableSelection): CurrentValues = CurrentValues(all, scope)

    fun without(name: String): CurrentValues = CurrentValues(all.filter { it.variable.name != name }, scope)

    /** Null if there is no such variable. */
    fun valueOf(
        reference: Reference,
        globals: Globals,
    ): ReferencedValue? =
        byName[reference.name]?.let { variable ->
            val value = currentValue(variable)
            val path = reference.path
            val whole = if (path == null) variable.reference(value) else variable.reference(value, path)
            variable.withInterval(whole, globals)
        } ?: oldInterval(reference.name, globals)

    private fun oldInterval(
        name: String,
        globals: Globals,
    ): ReferencedValue? {
        val variable = byName[name.removePrefix(OLD_INTERVAL_NAME)]?.variable
        val isInterval = name.startsWith(OLD_INTERVAL_NAME) && variable is Variable.Interval
        val length = if (isInterval) globals.range?.let(variable::automaticLength) else null
        return length?.let { ReferencedValue.single(name, value = it) }
    }

    /**
     * The options that the value of [name] stands for, or null if there is no such variable. A variable without a value
     * has one option without a value, so a repeated panel does not disappear.
     */
    fun choicesOf(name: String): List<VariableOption>? =
        byName[name]?.let { variable ->
            variable.optionsOf(currentValue(variable)).ifEmpty {
                val text = if (variable.variable.offeredChoice.hasAll) ALL else NONE
                listOf(VariableOption(text = text, value = ""))
            }
        }

    fun filters(): List<ActiveFilters> =
        byName.values.mapNotNull { resolved ->
            val variable = resolved.variable as? Variable.Filters
            val value = currentValue(resolved) as? VariableValue.Filtered
            if (variable == null || value == null) null else ActiveFilters(variable, value)
        }

    fun inLinks(): Map<String, VariableValue> =
        byName.values.filter { it.isInLinks }.associate { it.variable.name to currentValue(it) }

    /** The query of an address with the values of all variables. A query that is longer than [room] is cut. */
    fun addressQuery(room: Int): String =
        buildString {
            for (variable in byName.values.filter { it.isInLinks }) {
                if (length > room) break
                if (isNotEmpty()) append('&')
                val value = variable.reference(currentValue(variable))
                append(ValueFormat.QUERYPARAM.format(value.copy(room = room - length)))
            }
        }

    private fun currentValue(variable: ResolvedVariable) = scope.values[variable.variable.name] ?: variable.value
}

private fun ResolvedVariable.withInterval(
    value: ReferencedValue,
    globals: Globals,
): ReferencedValue =
    if (variable is Variable.Interval && value.values == listOf(AUTOMATIC_OPTION.value)) {
        val interval = globals.range?.let(variable::automaticLength)
        value.copy(options = value.options.map { it.copy(value = interval ?: it.value) })
    } else {
        value
    }

// A constant belongs to its dashboard, so Grafana never puts it into an address.
private val ResolvedVariable.isInLinks: Boolean
    get() = variable.traits.isInLinks && variable !is Variable.Constant
