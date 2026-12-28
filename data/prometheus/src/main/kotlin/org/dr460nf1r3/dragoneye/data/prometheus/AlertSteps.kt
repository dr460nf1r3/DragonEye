package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertStateRequest
import java.time.Duration
import java.time.Instant
import kotlin.math.ceil
import kotlin.time.DurationUnit

/**
 * The times at which Prometheus reads the state of an alert. They stay the same for the next refresh. Each step reads
 * the time since the step before it, and the last one is not over [until] the newest state. No alert is thus lost.
 */
internal data class AlertSteps(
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
        /** Two samples of a series are one [interval] apart, so a shorter step would have no sample. */
        fun covering(
            interval: kotlin.time.Duration,
            request: AlertStateRequest,
            until: Instant,
        ): AlertSteps {
            val shortest = interval.coerceAtLeast(request.resolution).toDouble(DurationUnit.SECONDS)
            val step = ceil(shortest).toLong().coerceAtLeast(1)
            return AlertSteps(
                first = Instant.ofEpochSecond(request.range.start.epochSecond / step * step),
                last = Instant.ofEpochSecond(Math.ceilDiv(until.epochSecond, step) * step),
                step = Duration.ofSeconds(step),
                until = until,
            )
        }
    }
}
