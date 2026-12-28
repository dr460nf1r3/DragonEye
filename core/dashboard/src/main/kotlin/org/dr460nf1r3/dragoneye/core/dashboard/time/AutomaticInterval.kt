package org.dr460nf1r3.dragoneye.core.dashboard.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.TimeRange

private const val AUTOMATIC = "\$__auto"

private val GRAFANA_DEFAULT = Variable.Interval.Automatic(steps = 30, minimum = "10s")

/** The option of an interval variable whose length depends on the time range. */
internal val AUTOMATIC_OPTION = VariableOption(text = "auto", value = AUTOMATIC)

/** A dashboard or a link can have an old name such as `$__auto_interval_step` for the same option. */
internal fun VariableOption.withAutomaticInterval(): VariableOption =
    if (value.startsWith(AUTOMATIC)) AUTOMATIC_OPTION else this

/** The name that the calculated interval of the [variable] has in a query. */
internal fun automaticIntervalOf(variable: Variable.Interval): String = "__auto_interval_${variable.name}"

/** The interval for each interval variable, by the name that it has in a query. */
internal fun automaticIntervals(
    variables: List<Variable>,
    range: TimeRange,
): Map<String, String> =
    variables.filterIsInstance<Variable.Interval>().associate { variable ->
        val automatic = variable.automatic ?: GRAFANA_DEFAULT
        val length = QueryInterval.milliseconds(range, points = automatic.steps, minimum = automatic.minimum)
        automaticIntervalOf(variable) to QueryInterval.text(length)
    }
