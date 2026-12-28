package org.dr460nf1r3.dragoneye.core.variableview

import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.chosen
import org.dr460nf1r3.dragoneye.core.ui.choice.hasWordsOf

/** A saved value that the query no longer gives is still in the list, because the panels use it. */
internal val ResolvedVariable.choices: List<VariableOption>
    get() {
        val known = options.mapTo(mutableSetOf()) { it.value }
        return chosen.filterNot { it.value in known } + options
    }

/** The options whose text has each word of the [search], in any order. */
internal fun List<VariableOption>.matching(search: String): List<VariableOption> =
    if (search.isBlank()) this else filter { it.text.hasWordsOf(search) }

/** What the user typed, if it is not one of these options. */
internal fun List<VariableOption>.newValue(search: String): String? =
    search.trim().takeIf { typed -> typed.isNotEmpty() && none { it.text == typed || it.value == typed } }

/** Other types have a fixed list of values. */
internal val Variable.isOpenForText: Boolean
    get() = traits.hasFreeInput && (this is Variable.Query || this is Variable.Custom || this is Variable.DataSource)
