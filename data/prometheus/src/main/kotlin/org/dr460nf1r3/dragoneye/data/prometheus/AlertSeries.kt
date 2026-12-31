package org.dr460nf1r3.dragoneye.data.prometheus

import java.time.Duration
import java.time.Instant

internal const val STATE_LABEL = "alertstate"
internal const val FIRING = "firing"
private val LONGEST_GAP = Duration.ofMinutes(5)

/**
 * What the range queries give for the rules with the same [steps]. If the answer for [all] is cut, [firing] has the
 * alerts that fire at the end.
 */
internal class AlertSeries(
    val steps: AlertSteps,
    all: Answer,
    firing: Answer?,
) {
    private val states =
        listOfNotNull(firing, all).flatMap { it.states.result }.associate { it.metric to it.samples.keys }

    // The value is the time at which an alert became active.
    private val starts = listOfNotNull(firing, all).flatMap { it.starts.result }.associate { it.metric to it.samples }

    val labels: Set<Map<String, String>> get() = states.keys
    val isFull: Boolean = all.isCut

    /** True if the server has a history of the [series] that is not in the answer. */
    fun lacks(series: Map<String, String>): Boolean = isFull && series !in states

    /**
     * The periods of one series, of which the last one is active if [active] has it. The range query can be older than
     * this answer, so it does not have each alert that is active.
     */
    fun periodsOf(
        series: Map<String, String>,
        active: ActiveAlerts,
    ): List<AlertPeriod> {
        val periods = periodsOf(states[series].orEmpty(), steps.step)
        val seen = active.times[series]
        val last = periods.lastOrNull()
        val isCut = active.canMiss(series) && last?.end == steps.last
        return when {
            seen != null && last?.reaches(seen) != true -> {
                periods +
                    AlertPeriod(steps.last, steps.last, isActive = true)
            }

            last == null -> {
                emptyList()
            }

            else -> {
                periods.dropLast(1) +
                    last.copy(isActive = seen != null || isCut)
            }
        }
    }

    /**
     * The exact start of a [period] of the series, or null. An alert that waits before it fires became active before,
     * so its firing state starts after the [wait]. This does not fit if the rule had a shorter waiting time before.
     */
    fun startOf(
        series: Map<String, String>,
        period: AlertPeriod,
        wait: Duration,
    ): Instant? {
        val start = starts[series - STATE_LABEL]?.get(period.start)?.let { timeOf(it) + wait } ?: return null
        val isInStep = wait.isZero || period.start <= steps.first || start > period.start - steps.step
        return start.takeIf { isInStep && it <= period.start }
    }

    private fun AlertPeriod.reaches(seen: Instant): Boolean {
        val latest = end + steps.step.coerceAtLeast(LONGEST_GAP)
        return latest >= seen || latest >= steps.until
    }

    /** The states and the starts of the same alerts. */
    data class Answer(
        val states: WireMatrix,
        val starts: WireMatrix,
    ) {
        val isCut: Boolean = states.result.size >= MOST_SERIES
    }
}
