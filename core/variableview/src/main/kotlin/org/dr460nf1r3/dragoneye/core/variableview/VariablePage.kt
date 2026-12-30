package org.dr460nf1r3.dragoneye.core.variableview

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey

/** One page of the sheet of the variables. The [section] is null for the variables of the whole dashboard. */
@Serializable
public sealed interface VariablePage {
    public val section: SectionKey?

    /** The list of the variables. */
    @Serializable
    public data class Overview(
        override val section: SectionKey?,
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

internal fun VariableEntry.page(section: SectionKey?): VariablePage {
    val name = variable.variable.name
    return when (this) {
        is VariableEntry.Value -> VariablePage.Value(name, section)
        is VariableEntry.Filter -> VariablePage.Filter(name, section, variable.filtered.filters.indexOf(filter))
        is VariableEntry.NewFilter -> VariablePage.Filter(name, section, index = null)
        is VariableEntry.Groups -> VariablePage.Groups(name, section)
    }
}

/** A single variable opens its options, if it has exactly one page for them and the user can change it. */
internal fun firstPage(
    variables: List<ResolvedVariable>,
    section: SectionKey?,
    isReadOnly: Boolean,
): VariablePage {
    val single = variables.singleOrNull()?.takeUnless { isReadOnly }?.variable
    return if (single?.hasOnePage == true) VariablePage.Value(single.name, section) else VariablePage.Overview(section)
}

private val Variable.hasOnePage: Boolean
    get() = this !is Variable.Switch && this !is Variable.Filters && this !is Variable.Unsupported

internal val VariablePage.OfVariable.key: VariableKey get() = VariableKey(name, section)
