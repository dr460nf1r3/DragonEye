package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome

/** What a sheet asks while the user edits the value of a variable. */
public interface VariableEditor {
    /** The options of a query variable whose query has `$__searchFilter`, for the [text] in the search field. */
    public suspend fun search(
        view: DashboardView,
        variable: VariableKey,
        text: String,
    ): Outcome<List<VariableOption>>

    /** The labels that a filter or a group of the variable can have. */
    public suspend fun labels(
        view: DashboardView,
        variable: VariableKey,
    ): Outcome<Suggestions>

    /** The values for a filter on the [label]. The other filters of the variable limit them. */
    public suspend fun values(
        view: DashboardView,
        variable: VariableKey,
        label: String,
    ): Outcome<Suggestions>

    /** What a filter of the variable can do, in the order in which the user sees it. */
    public suspend fun operators(
        view: DashboardView,
        variable: VariableKey,
    ): Outcome<List<LabelFilter.Operator>>
}
