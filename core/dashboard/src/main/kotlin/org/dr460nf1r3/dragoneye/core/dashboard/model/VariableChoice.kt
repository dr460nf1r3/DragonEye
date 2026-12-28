package org.dr460nf1r3.dragoneye.core.dashboard.model

private val NO_CHOICE = Variable.Choice(isMulti = false, hasAll = false, allValue = null)

/** What the user can choose. A type without a choice has one value and no "All". */
public val Variable.offeredChoice: Variable.Choice
    get() =
        when (this) {
            is Variable.Query -> choice

            is Variable.Custom -> choice

            is Variable.DataSource -> choice

            is Variable.Constant,
            is Variable.Interval,
            is Variable.Textbox,
            is Variable.Switch,
            is Variable.Filters,
            is Variable.Unsupported,
            -> NO_CHOICE
        }

/** The options that the user chose. They are empty for "All", whose text depends on the language. */
public val ResolvedVariable.chosen: List<VariableOption>
    get() = (value as? VariableValue.Chosen)?.options.orEmpty()

/** Several values in one text, as Grafana writes them. */
public fun List<VariableOption>.selectionText(): String = joinToString(" + ") { it.text }
