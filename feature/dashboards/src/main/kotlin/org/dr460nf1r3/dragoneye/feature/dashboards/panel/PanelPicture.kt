package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.isTable
import org.dr460nf1r3.dragoneye.core.chart.isZoomable
import org.dr460nf1r3.dragoneye.core.chart.time.text
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.dataFrom
import org.dr460nf1r3.dragoneye.core.ui.time.text
import org.dr460nf1r3.dragoneye.feature.dashboards.component.NO_DATA
import org.dr460nf1r3.dragoneye.feature.dashboards.component.UnfilteredMark
import java.time.Instant

// The height of the picture has a limit.
private const val TITLE_LINES = 3

/** What a reader needs who has only the picture. The times are never relative, because the picture gets older. */
@Composable
internal fun PictureHeader(
    state: FullScreenPanelState.Content,
    readAt: Instant,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val lines =
        listOfNotNull(
            state.viewport?.run { toWindow().text(state.zone) },
            state.zone.text(),
            dataFrom(readAt, state.zone),
        )
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap), modifier = modifier) {
        Text(
            text = state.panel.title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            maxLines = TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        lines.forEach { Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
        UnfilteredMark(state.result, hasDetails = true)
    }
}

/** The panel as in a dashboard, but with all of its legend, and a table as the user sorted and filtered it. */
@Composable
internal fun PanelPicture(
    state: FullScreenPanelState.Content,
    table: TableControl,
    modifier: Modifier = Modifier,
) {
    val answer = state.result.answer
    PanelChart(
        panel = state.panel,
        data = answer?.data ?: NO_DATA,
        modifier = modifier.fillMaxSize(),
        range = if (state.panel.content.isZoomable) state.viewport else answer?.range,
        zone = state.zone,
        events = state.events?.let(::StableList),
        touch = PanelTouch(onPoint = {}, onLink = {}, table = table).takeIf { state.panel.content.isTable },
    )
}
