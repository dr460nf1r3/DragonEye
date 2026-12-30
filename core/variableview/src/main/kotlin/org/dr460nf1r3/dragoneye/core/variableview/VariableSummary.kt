package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable

/** What the button of the variables says about all of them. */
@Immutable
internal data class VariableSummary(
    val main: ResolvedVariable,
    /** The number of the variables that are only in the sheet. */
    val others: Int,
    /** The first variable that failed, or else the first one that loads. The main one can be complete at that time. */
    val unfinished: ResolvedVariable?,
)

/** Null without a variable. */
internal fun List<ResolvedVariable>.summary(): VariableSummary? {
    val main = minWithOrNull(compareBy({ it.isInMenu }, { it.variable.importance })) ?: return null
    return VariableSummary(
        main = main,
        others = size - 1,
        unfinished = find { it.problem != null } ?: find { it.isLoading },
    )
}

// A query finds its values in the monitored system, so they say what the panels show. A data source and an interval
// only say how the panels get it. The order of the dashboard decides between two variables of the same importance.
private val Variable.importance: Int
    get() =
        when (this) {
            is Variable.Query -> 0
            is Variable.Custom, is Variable.Textbox -> 1
            is Variable.Filters -> 2
            is Variable.DataSource, is Variable.Interval, is Variable.Switch -> 3
            is Variable.Constant, is Variable.Unsupported -> 4
        }
