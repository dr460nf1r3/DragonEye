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

/** The name before the one of its variable that the calculated interval had in an old query. */
internal const val OLD_INTERVAL_NAME = "__auto_interval_"

/** The length of the automatic option for the [range]. */
internal fun Variable.Interval.automaticLength(range: TimeRange): String {
    val automatic = automatic ?: GRAFANA_DEFAULT
    return QueryInterval.text(
        QueryInterval.milliseconds(range, points = automatic.steps, minimum = automatic.minimum),
    )
}
