package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.event.SAMPLE_EVENTS
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent

/** Charts with their annotations and alerts. */
internal val EVENT_SCENES: Map<String, PanelScene> =
    mapOf(
        "events_time_series" to SCENES.getValue("time_series_gaps").copy(events = SAMPLE_EVENTS),
        "events_annotations" to
            SCENES.getValue("time_series_gaps").copy(events = SAMPLE_EVENTS.filterIsInstance<ChartEvent.Annotation>()),
        "events_timeline" to SCENES.getValue("state_timeline").copy(events = SAMPLE_EVENTS),
    )
