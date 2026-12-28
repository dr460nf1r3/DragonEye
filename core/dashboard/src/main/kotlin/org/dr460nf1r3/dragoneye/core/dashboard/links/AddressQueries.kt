package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ValueFormat
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.reference
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable

/** The period as a part of an address. */
internal fun timeQueryOf(window: TimeWindow): String = "from=${window.from}&to=${window.to}"

/** The values as a part of an address. It is empty if there is no variable. */
internal fun variableQueryOf(variables: List<ResolvedVariable>): String =
    givenIn(variables).joinToString("&") { ValueFormat.QUERYPARAM.format(it.reference(it.value)) }

/** A constant belongs to its dashboard, so Grafana never puts it into an address. */
internal fun givenIn(variables: List<ResolvedVariable>): List<ResolvedVariable> =
    variables.filterNot { it.variable is Variable.Constant }
