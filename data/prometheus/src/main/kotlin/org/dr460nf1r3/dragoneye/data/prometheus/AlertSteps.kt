package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import org.dr460nf1r3.dragoneye.core.query.rule.ChartRule
import org.dr460nf1r3.dragoneye.core.query.rule.RuleGroup
import java.time.Duration
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

private val SHORTEST = 1.seconds

/** The times at which Prometheus reads the state of an alert. They stay the same for the next refresh. */
internal class AlertSteps private constructor(
    val first: Instant,
    val last: Instant,
    val step: Duration,
    /** The time of the newest state, because the server knows nothing about the time after now. */
    val until: Instant,
) {
    val parameters: List<Pair<String, String>>
        get() =
            listOf(
                "start" to first.epochSecond.toString(),
                "end" to last.epochSecond.toString(),
                "step" to step.seconds.toString(),
            )

    companion object {
        /**
         * Two samples of a series are one evaluation of its rule apart. A longer step loses no alert, because each step
         * reads the highest sample since the step before it.
         */
        fun forRequest(
            groups: List<RuleGroup>,
            rules: List<ChartRule>,
            request: AlertStateRequest,
            now: Instant,
        ): AlertSteps {
            val used = rules.map { it.rule }.toSet()
            val interval = groups.filter { group -> group.rules.any(used::contains) }.maxOf { it.interval }
            val step = maxOf(a = interval, b = request.resolution, c = SHORTEST).inWholeSeconds
            val until = minOf(request.range.end, now)
            return AlertSteps(
                first = Instant.ofEpochSecond(request.range.start.epochSecond / step * step),
                last = Instant.ofEpochSecond(until.epochSecond / step * step),
                step = Duration.ofSeconds(step),
                until = until,
            )
        }
    }
}
