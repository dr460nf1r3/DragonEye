package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.panel.FittingRows
import org.dr460nf1r3.dragoneye.core.chart.panel.MoreItems
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelMessage
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.ZoneId

/** The rows of an [answer], which can be a snapshot without them. The full screen [isLarge] and has all rows. */
@Composable
internal fun ListingPanel(
    content: PanelContent.Listing,
    answer: PanelState.Ready,
    zone: ZoneId,
    isLarge: Boolean,
    onAction: (ListingAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val items = answer.data.items) {
        null -> {
            PanelMessage(Severity.NEUTRAL, stringResource(R.string.dashboards_panel_not_saved), modifier)
        }

        is DashboardItems -> {
            DashboardRows(content = content, items = items, isLarge = isLarge, onAction = onAction, modifier = modifier)
        }

        is NewsItems -> {
            NewsRows(
                items = items,
                time = ShownTime(now = answer.range.end, zone = zone),
                isLarge = isLarge,
                onAction = onAction,
                modifier = modifier,
            )
        }

        is AnnotationItems -> {
            AnnotationRows(
                content = content,
                items = items,
                zone = zone,
                isLarge = isLarge,
                onAction = onAction,
                modifier = modifier,
            )
        }

        is AlertItems -> {
            AlertRows(
                content = content,
                items = items,
                time = ShownTime(now = answer.range.end, zone = zone),
                isLarge = isLarge,
                onAction = onAction,
                modifier = modifier,
            )
        }
    }
}

/** All [lines] in full screen, and only the ones that fit in the dashboard. */
@Composable
internal fun <T : ListingLine> Lines(
    lines: ListingLines<T>,
    isLarge: Boolean,
    modifier: Modifier = Modifier,
    line: @Composable (T) -> Unit,
) {
    if (isLarge) {
        LazyColumn(modifier.fillMaxSize()) {
            items(lines.values, contentType = { it.role }) { line(it) }
        }
    } else {
        FittingLines(lines, modifier.fillMaxSize(), line)
    }
}

@Composable
private fun <T : ListingLine> FittingLines(
    lines: ListingLines<T>,
    modifier: Modifier = Modifier,
    line: @Composable (T) -> Unit,
) {
    FittingRows(
        count = lines.values.size,
        more = { shown ->
            MoreItems(
                count = lines.hiddenAfter(shown),
                modifier = Modifier.padding(top = MaterialTheme.spacing.lineGap),
                worst = lines.worstAfter(shown),
            )
        },
        modifier = modifier,
        lastOf = lines::withoutLastHeading,
    ) { line(lines.values[it]) }
}
