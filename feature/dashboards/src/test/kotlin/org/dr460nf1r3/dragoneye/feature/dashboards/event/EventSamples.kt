package org.dr460nf1r3.dragoneye.feature.dashboards.event

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationRights
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.UID
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import java.time.Duration

internal const val PANEL_ID = 7L

internal val BUILT_IN =
    annotationQuery("Annotations & Alerts", Source.ThisDashboard(limit = 100)).copy(isBuiltIn = true)
internal val DEPLOYMENTS =
    annotationQuery("Deployments", Source.Tagged(tags = listOf("deploy", "web"), isAnyEnough = true, limit = 100))

/** What the user of the samples wrote on the chart of the CPU. */
internal val OWN =
    ChartEvent.Annotation(
        start = NOW - Duration.ofMinutes(100),
        end = null,
        text = "Restarted web-1, see https://docs.example/runbook.",
        tags = listOf("deploy", "web"),
        color = "blue",
        id = 1,
        dashboardUid = UID,
        panelId = PANEL_ID,
        author = "dragon",
    )
internal val FOREIGN =
    OWN.copy(
        start = NOW - Duration.ofMinutes(70),
        end = NOW - Duration.ofMinutes(45),
        title = "Maintenance",
        text = "Disks replaced",
        color = "purple",
        id = 2,
        author = "admin",
    )
internal val FIRING =
    ChartEvent.AlertState(
        start = NOW - Duration.ofMinutes(30),
        end = NOW,
        name = "HighCpuLoad",
        severity = "critical",
        isFiring = true,
        labels = mapOf("instance" to "web-1:9100"),
        expression = "node_load1 > 0.9",
        isActive = true,
    )

/** Grafana permits everything on it, and it shows what users write. */
internal val ANNOTATED: Dashboard =
    dashboard(row(panel("cpu", title = "CPU").copy(id = PANEL_ID), panel("memory").copy(id = 8))).copy(
        annotations = listOf(BUILT_IN, DEPLOYMENTS),
        annotationRights = AnnotationRights(isAddingAllowed = true, isEditingAllowed = true, isDeletingAllowed = true),
    )

internal fun annotationQuery(
    name: String,
    source: Source,
) = AnnotationQuery(name = name, color = "blue", isOn = true, isHidden = false, isBuiltIn = false, source = source)
