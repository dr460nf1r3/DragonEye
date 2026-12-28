package org.dr460nf1r3.dragoneye.core.variableview

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey

/** One page of the sheet of the variables. The [section] is null for the variables of the whole dashboard. */
@Serializable
public sealed interface VariablePage {
    public val section: SectionKey?

    /** The list of the variables. With [isMenu] it only has the ones that Grafana has in a menu. */
    @Serializable
    public data class Overview(
        override val section: SectionKey?,
        val isMenu: Boolean = false,
    ) : VariablePage

    /** A page about the variable with this [name]. */
    @Serializable
    public sealed interface OfVariable : VariablePage {
        public val name: String
    }

    @Serializable
    public data class Value(
        override val name: String,
        override val section: SectionKey?,
    ) : OfVariable

    /** The [index] is the place of the filter in the variable. It is null for a new one. */
    @Serializable
    public data class Filter(
        override val name: String,
        override val section: SectionKey?,
        val index: Int?,
    ) : OfVariable

    @Serializable
    public data class Groups(
        override val name: String,
        override val section: SectionKey?,
    ) : OfVariable
}

/** Null for a chip that opens no page. */
internal fun VariableChip.page(section: SectionKey?): VariablePage? =
    when (this) {
        VariableChip.Overview -> VariablePage.Overview(section)
        is VariableChip.More -> VariablePage.Overview(section, isMenu = true)
        is VariableChip.Value -> VariablePage.Value(variable.variable.name, section)
        is VariableChip.Filter -> VariablePage.Filter(variable.variable.name, section, variable.placeOf(this))
        is VariableChip.NewFilter -> VariablePage.Filter(variable.variable.name, section, index = null)
        is VariableChip.Groups -> VariablePage.Groups(variable.variable.name, section)
        VariableChip.Reset -> null
    }

internal val VariablePage.OfVariable.key: VariableKey get() = VariableKey(name, section)

private fun ResolvedVariable.placeOf(chip: VariableChip.Filter): Int = filtered.filters.indexOf(chip.filter)
