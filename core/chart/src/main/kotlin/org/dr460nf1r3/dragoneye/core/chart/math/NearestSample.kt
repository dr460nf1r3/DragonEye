package org.dr460nf1r3.dragoneye.core.chart.math

import kotlin.math.abs

/** The samples must be in the order of their time. */
internal fun <T> List<TimedValue<T>>.nearest(time: Long): TimedValue<T>? {
    val index = binarySearchBy(time) { it.time }
    val next = if (index >= 0) index else -index - 1
    return listOfNotNull(getOrNull(next - 1), getOrNull(next)).minByOrNull { abs(it.time - time) }
}

/**
 * The value at the [time] of the cursor, which can be the time of a sample of another series. The value can be up to
 * [distance] milliseconds away.
 */
internal fun <T : Any> List<TimedValue<T>>.valueNear(
    time: Long,
    distance: Long,
): T? = sampleNear(time, distance)?.value

/** The same as [valueNear] with the time of the value. */
internal fun <T : Any> List<TimedValue<T>>.sampleNear(
    time: Long,
    distance: Long,
): TimedValue<T>? = filter { it.value != null }.nearest(time)?.takeIf { abs(it.time - time) <= distance }
