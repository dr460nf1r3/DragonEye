package org.dr460nf1r3.dragoneye.core.chart.math

/** Each sample lasts for one [step], but not longer than until the next one. */
internal fun <T : Any> sampleSpans(
    samples: List<TimedValue<T>>,
    step: Long,
): List<StateSpan<T>> =
    samples.mapIndexedNotNull { index, (time, value) ->
        val end = samples.getOrNull(index + 1)?.time ?: Long.MAX_VALUE
        value?.let { StateSpan(start = time, end = minOf(a = time + step, b = end), value = it) }
    }
