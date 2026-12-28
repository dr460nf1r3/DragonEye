package org.dr460nf1r3.dragoneye.core.dashboard.events

import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.LegendOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import kotlin.time.Duration

internal val OWN = Source.ThisDashboard(limit = 100)
internal val TAGGED = Source.Tagged(tags = listOf("deploy"), isAnyEnough = false, limit = 100)

internal fun annotation(
    text: String,
    id: Long? = null,
    panelId: Long? = null,
): ChartEvent.Annotation =
    ChartEvent.Annotation(
        start = START,
        end = null,
        text = text,
        tags = emptyList(),
        color = "red",
        id = id,
        panelId = panelId,
    )

internal fun query(
    source: Source,
    name: String = "Notes",
    panels: AnnotationQuery.PanelChoice? = null,
): AnnotationQuery =
    AnnotationQuery(
        name = name,
        color = "red",
        isOn = true,
        isHidden = false,
        isBuiltIn = false,
        source = source,
        panels = panels,
    )

internal fun chart(
    key: String,
    expression: String = "up",
): Panel =
    panel(key, expression).run {
        copy(
            id = key.toLong(),
            content =
                PanelContent
                    .TimeSeries(LegendOptions(isVisible = true, isTable = false, calculations = emptyList())),
            targets = targets.map { it.copy(sourceUid = SAMPLE_PROFILE.prometheusUid) },
        )
    }

internal fun requestOf(
    resolved: ResolvedDashboard,
    vararg queries: AnnotationQuery,
    refresh: Duration? = null,
): EventRequest =
    EventRequest(
        profile = SAMPLE_PROFILE,
        resolved = resolved,
        window = LAST_HOUR,
        refresh = refresh,
        queries = queries.toList(),
        hasAlertStates = true,
        width = 360,
    )
