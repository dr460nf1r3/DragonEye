package org.dr460nf1r3.dragoneye.core.chart.event

import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_START
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import java.time.Duration

private const val SAMPLE_MINUTES = 180L

/** The times are the minutes after the start of the sample data. */
internal fun annotation(
    start: Long,
    end: Long? = null,
    text: String = "Restarted",
    color: String = "rgba(0, 211, 255, 1)",
) = ChartEvent.Annotation(
    start = SAMPLE_START + Duration.ofMinutes(start),
    end = end?.let { SAMPLE_START + Duration.ofMinutes(it) },
    text = text,
    tags = emptyList(),
    color = color,
)

internal fun alert(
    start: Long,
    end: Long? = null,
    isFiring: Boolean = true,
    severity: String? = "critical",
    name: String = "QueueFull",
) = ChartEvent.AlertState(
    start = SAMPLE_START + Duration.ofMinutes(start),
    end = SAMPLE_START + Duration.ofMinutes(end ?: SAMPLE_MINUTES),
    name = name,
    severity = severity,
    isFiring = isFiring,
    isActive = end == null,
)

/** Two points, a range, an alert that waited before it fired, and another one until the end. */
internal val SAMPLE_EVENTS =
    listOf(
        annotation(start = 20, text = "Restarted the queue"),
        annotation(start = 95, end = 125, text = "Maintenance of the node", color = "purple"),
        annotation(start = 160, text = "Release 1.2", color = "orange"),
        alert(start = 40, end = 50, isFiring = false),
        alert(start = 50, end = 80),
        alert(start = 150, severity = "warning", name = "SlowQueue"),
    )
