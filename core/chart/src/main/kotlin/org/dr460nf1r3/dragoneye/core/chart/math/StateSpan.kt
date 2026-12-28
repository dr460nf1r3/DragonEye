package org.dr460nf1r3.dragoneye.core.chart.math

/** A state that did not change from the [start] to the [end]. */
internal data class StateSpan<out T>(
    val start: Long,
    val end: Long,
    val value: T,
)

/** Each state lasts until the next sample, and the last one until the [end] of the panel. */
internal fun <T : Any> stateSpans(
    samples: List<TimedValue<T>>,
    end: Long,
    isMergingEqualValues: Boolean,
): List<StateSpan<T>> {
    val spans =
        samples.mapIndexedNotNull { index, sample ->
            val spanEnd = samples.getOrNull(index + 1)?.run { time.coerceAtMost(end) } ?: end
            sample.value?.takeIf { sample.time < spanEnd }?.let { value ->
                StateSpan(start = sample.time, end = spanEnd, value = value)
            }
        }
    return if (isMergingEqualValues) spans.merged() else spans
}

private fun <T : Any> List<StateSpan<T>>.merged(): List<StateSpan<T>> =
    fold(mutableListOf()) { merged, span ->
        val previous = merged.lastOrNull()
        if (previous?.value == span.value && previous.end == span.start) {
            merged[merged.lastIndex] = previous.copy(end = span.end)
        } else {
            merged += span
        }
        merged
    }
