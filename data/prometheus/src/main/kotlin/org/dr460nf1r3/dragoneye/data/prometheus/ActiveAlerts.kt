package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

// Prometheus forgets a sample after five minutes. This server can have a shorter time.
private val LONGEST_SURE_INTERVAL = 1.minutes
private const val EVALUATION_DELAY = 10
private val CLOCK_ERROR = Duration.ofMinutes(1)
private const val METRIC_NAME = "__name__"

/**
 * The alerts that have a state at the end of the period, with the time at which the server says so. Only this answer
 * can tell an alert that ended from one whose next evaluation is not ready.
 */
internal class ActiveAlerts(
    answer: WireVector,
) {
    val times: Map<Map<String, String>, Instant> =
        answer.result.mapNotNull { sample -> sample.time?.let { sample.metric - METRIC_NAME to it } }.toMap()

    /** True if there can be more of them than the app reads. */
    val isFull: Boolean = answer.result.size >= MOST_SERIES
    private val hasOnlyFiring = answer.result.all { it.metric[STATE_LABEL] == FIRING }

    /** True if this answer can be without the [series] although it is active. The ones that fire come first. */
    fun canMiss(series: Map<String, String>): Boolean = isFull && (hasOnlyFiring || series[STATE_LABEL] != FIRING)

    companion object {
        /**
         * A group with a long interval has no sample for most of the time, so its last evaluation counts. For now, the
         * request has no time, because the clock of the phone can be wrong. A firing alert has a higher value than a
         * pending one, so the limit of the answer takes the pending ones first.
         */
        fun parametersFor(
            rules: Map<kotlin.time.Duration, List<ChartRule>>,
            range: TimeRange,
            now: Instant,
        ): List<Pair<String, String>> {
            val slow =
                rules.filterKeys { it > LONGEST_SURE_INTERVAL }.map { (interval, used) ->
                    AlertExpressions(used) to interval.inWholeSeconds + EVALUATION_DELAY
                }
            val parts = listOf(AlertExpressions(rules.values.flatten()) to null) + slow
            val firing = parts.map { (part, window) -> "${part.firingNow(window)} + 1" }
            val all = (firing + parts.map { (part, window) -> part.now(window) }).joinToString(" or ")
            val time = "time" to range.end.epochSecond.toString()
            return listOf("query" to "sort_desc($all)", "limit" to "$MOST_SERIES") +
                listOfNotNull(time.takeIf { range.end + CLOCK_ERROR < now })
        }
    }
}
