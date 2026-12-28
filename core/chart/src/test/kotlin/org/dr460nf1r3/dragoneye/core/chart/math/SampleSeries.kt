package org.dr460nf1r3.dragoneye.core.chart.math

/** Has room for four parts, as an axis on a phone. */
internal val MEDIUM_AXIS = AxisLength(length = 140.0, minimumDistance = 30.0)

/** One sample for each value, [step] apart. */
internal fun <T> samplesOf(
    vararg values: T?,
    step: Long = 10,
): List<TimedValue<T>> = values.mapIndexed { index, value -> TimedValue(index * step, value) }

internal fun pointsOf(vararg values: Double): List<PlotPoint> =
    values.mapIndexed { index, value -> PlotPoint(time = index.toLong(), base = 0.0, top = value) }
