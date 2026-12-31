package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.nameMatcher
import java.time.Duration

/** The expressions for the alerts of the [rules]. Prometheus decides which series of a cut answer it returns. */
internal class AlertExpressions(
    rules: List<ChartRule>,
) {
    private val names = rules.nameMatcher()
    private val all = "ALERTS{$names}"
    private val firing = """ALERTS{$names,$STATE_LABEL="$FIRING"}"""
    private val starts = "ALERTS_FOR_STATE{$names}"

    /** The states and the starts of each alert. */
    fun history(step: Duration): Pair<String, String> = all.within(step) to starts.within(step)

    /**
     * The same for the alerts that fire at the end, also if they end in the last steps. The last step can be after now,
     * so the time of one step before it counts too.
     */
    fun firingHistory(step: Duration): Pair<String, String> {
        val firingAtEnd = "and ignoring($STATE_LABEL) last_over_time($firing[${(step + step).seconds}s] @ end())"
        return "${firing.within(step)} $firingAtEnd" to "${starts.within(step)} $firingAtEnd"
    }

    /** The states at one time, and with a [window] the last ones in it. */
    fun now(window: Long?): String = all.within(window)

    fun firingNow(window: Long?): String = firing.within(window)

    private fun String.within(step: Duration) = within(step.seconds)

    private fun String.within(window: Long?) = if (window == null) this else "max_over_time($this[${window}s])"
}
