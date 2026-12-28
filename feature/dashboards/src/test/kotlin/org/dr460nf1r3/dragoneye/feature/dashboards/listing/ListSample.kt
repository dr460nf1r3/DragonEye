package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.UTC
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.PanelRow
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelScreen
import org.dr460nf1r3.dragoneye.feature.dashboards.panel.FullScreenPanelState
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.picture

internal const val GERMAN = "de-$PHONE"

internal data class ListSample(
    val title: String,
    val content: PanelContent.Listing,
    val items: PanelItems?,
    val error: StackError? = null,
)

/** The panels in two columns, as Grafana places them. */
internal fun List<ListSample>.toDashboard(): DashboardState.Content {
    val places = List(size) { GridPosition(x = it % 2 * 12, y = it / 2 * 8, width = 12, height = 8) }
    val panels = zip(places) { sample, place -> panel(sample.title, grid = place, content = sample.content) }
    return CONTENT.copy(
        title = "Overview",
        variables = emptyList(),
        links = emptyList(),
        rows = listOf(PanelRow(key = "0", title = null, isCollapsed = false, panels = panels)),
        results = associate { PanelKey(it.title) to it.result },
    )
}

internal fun ListSample.toFullScreen() =
    FullScreenPanelState.Content(
        panel = panel(title, content = content),
        result = result,
        viewport = RANGE,
        isZoomed = false,
        isRangeApplicable = false,
        zone = UTC,
        snapshot = null,
        problem = error,
    )

private val ListSample.result: PanelResult get() = PanelResult(answer = items?.let(::answer), error = error)

internal fun inFullScreen(
    name: String,
    sample: ListSample,
) = picture(name) { AtTime(NOW) { FullScreenPanelScreen(sample.toFullScreen(), onAction = {}) } }
