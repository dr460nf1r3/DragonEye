package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.runtime.Stable
import org.dr460nf1r3.dragoneye.core.chart.mark.MarkColor
import org.dr460nf1r3.dragoneye.core.diagram.flamegraph.PACKAGE_COLORS
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import java.time.Duration
import java.time.temporal.ChronoUnit

private const val NANOSECONDS = 1_000_000

/** A trace with the texts and the colours of its spans. The scene never changes, and new data gives a new one. */
@Stable
internal class TraceScene(
    val trace: Trace,
    private val times: TimeText,
) {
    private val services =
        trace.rows
            .asSequence()
            .map { it.span.service }
            .distinct()
            .withIndex()
            .associate { it.value to it.index }

    private val spans = trace.rows.associate { it.span.id to it.span }

    fun spanOf(id: String): Span? = spans[id]

    fun colorOf(service: String): MarkColor =
        MarkColor.named(PACKAGE_COLORS[services.getValue(service) % PACKAGE_COLORS.size])

    fun durationOf(milliseconds: Double): String =
        times.duration(Duration.ofNanos((milliseconds * NANOSECONDS).toLong()), ChronoUnit.MILLIS)
}
