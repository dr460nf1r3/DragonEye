package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection

/** What a link gives to the dashboard that it opens. Null for the parts that the link does not have. */
internal fun startWith(
    window: TimeWindow?,
    variables: List<ResolvedVariable>?,
): DashboardStart =
    DashboardStart(
        window = window,
        selection = VariableSelection(givenIn(variables.orEmpty()).associate { it.variable.name to it.value }),
    )
