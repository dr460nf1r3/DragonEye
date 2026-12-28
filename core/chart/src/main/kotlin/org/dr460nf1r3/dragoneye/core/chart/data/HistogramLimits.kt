package org.dr460nf1r3.dragoneye.core.chart.data

/** The lower and the upper limit of each row of a histogram, and how the [text] of a limit is. */
internal data class HistogramLimits(
    val pairs: List<Pair<Double?, Double?>>,
    val text: (Double) -> String,
)

/** Buckets with [names] have no numbers, so each one gets the size 1. The last one can have the same name two times. */
internal fun limitsOf(names: List<Pair<String, String>>): HistogramLimits =
    HistogramLimits(
        pairs =
            names.mapIndexed { index, (low, high) ->
                index.toDouble() to (if (low == high) index else index + 1).toDouble()
            },
        text = { limit -> names.getOrNull(limit.toInt())?.first ?: names.last().second },
    )
