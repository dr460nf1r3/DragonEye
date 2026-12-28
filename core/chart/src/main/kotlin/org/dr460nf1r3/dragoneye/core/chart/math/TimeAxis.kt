package org.dr460nf1r3.dragoneye.core.chart.math

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val HOURS_PER_DAY = 24
private const val MONTHS_PER_YEAR = 12
private const val YEARS_FACTOR = 10
private const val LONGEST_STEPS = 7

// A tick on the last days of a month is too close to the first day of the next one.
private const val SMALLEST_SHARE = 0.7

/**
 * Ticks at times that are round on the clock of the [zone].
 * Ported from timeAxisSplits in src/opts.js of uPlot 1.6.32 (MIT).
 */
internal fun timeTicks(
    window: LongRange,
    size: AxisLength,
    zone: ZoneId,
): TimeTicks {
    val length = Duration.ofMillis(window.last - window.first)
    val exact = length.toMillis() * size.minimumDistance / size.length
    val step = TIME_STEPS.firstOrNull { it.duration.toMillis() >= exact } ?: longestStep(exact)
    val start = Instant.ofEpochMilli(window.first).atZone(zone)
    val times =
        when (step.unit) {
            TimeStepUnit.HOUR -> if (step.amount == 1) clockTimes(start, step) else hourTimes(start, step.amount)
            TimeStepUnit.DAY -> dayTimes(start, step.amount)
            TimeStepUnit.MONTH -> monthTimes(start, step.amount)
            TimeStepUnit.YEAR -> yearTimes(start, step.amount)
            TimeStepUnit.MILLISECOND, TimeStepUnit.SECOND, TimeStepUnit.MINUTE -> clockTimes(start, step)
        }
    return TimeTicks(
        times =
            times
                .dropWhile { it < window.first }
                .takeWhile { it <= window.last }
                .distinct()
                .toList(),
        detail = timeDetail(step.duration, length),
    )
}

// The ticks of a very long time stay as far apart as those of a short one, so there are never many of them.
private fun longestStep(exact: Double): TimeStep =
    generateSequence(TIME_STEPS.last()) { it.copy(amount = it.amount * YEARS_FACTOR) }
        .take(LONGEST_STEPS)
        .run { firstOrNull { it.duration.toMillis() >= exact } ?: last() }

// A change of the clock moves whole hours, so these steps stay round.
private fun clockTimes(
    start: ZonedDateTime,
    step: TimeStep,
): Sequence<Long> {
    val milliseconds = step.duration.toMillis()
    val midnight = start.toLocalDate().atStartOfDay(start.zone).milliseconds()
    val first = midnight + Math.ceilDiv(start.milliseconds() - midnight, milliseconds) * milliseconds
    return generateSequence(first) { it + milliseconds }
}

private fun hourTimes(
    start: ZonedDateTime,
    amount: Int,
): Sequence<Long> =
    start.dates { it.plusDays(1) }.flatMap { date ->
        (0..<HOURS_PER_DAY step amount).map { date.atTime(LocalTime.of(it, 0)).atZone(start.zone).milliseconds() }
    }

private fun dayTimes(
    start: ZonedDateTime,
    amount: Int,
): Sequence<Long> =
    start.dates { it.withDayOfMonth(1).plusMonths(1) }.flatMap { date ->
        val month = date.withDayOfMonth(1)
        (0..<month.lengthOfMonth() step amount)
            .filter { it == 0 || month.lengthOfMonth() - it >= amount * SMALLEST_SHARE }
            .map { month.plusDays(it.toLong()).startIn(start.zone) }
    }

private fun monthTimes(
    start: ZonedDateTime,
    amount: Int,
): Sequence<Long> =
    start.dates { it.plusYears(1) }.flatMap { date ->
        (0..<MONTHS_PER_YEAR step amount).map { date.withDayOfYear(1).plusMonths(it.toLong()).startIn(start.zone) }
    }

private fun yearTimes(
    start: ZonedDateTime,
    amount: Int,
): Sequence<Long> =
    generateSequence(Math.floorDiv(start.year, amount) * amount) { it + amount }
        .map { LocalDate.of(it, 1, 1).startIn(start.zone) }

private fun ZonedDateTime.dates(next: (LocalDate) -> LocalDate): Sequence<LocalDate> =
    generateSequence(toLocalDate(), next)

private fun LocalDate.startIn(zone: ZoneId): Long = atStartOfDay(zone).milliseconds()

private fun ZonedDateTime.milliseconds(): Long = toInstant().toEpochMilli()
