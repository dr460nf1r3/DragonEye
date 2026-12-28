package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.event.EventIcon
import org.dr460nf1r3.dragoneye.core.chart.event.name
import org.dr460nf1r3.dragoneye.core.chart.format.Region
import org.dr460nf1r3.dragoneye.core.chart.format.dateTimeText
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** All [rows] with their value at the [cursor], or with their last value without one. */
@Composable
internal fun CursorLegend(
    rows: StableList<CursorRow>,
    cursor: Long?,
    region: Region,
    modifier: Modifier = Modifier,
    events: StableList<ChartEvent> = StableList(emptyList()),
    heading: @Composable (title: @Composable (Modifier) -> Unit) -> Unit = { it(Modifier) },
) {
    Column(modifier) {
        heading { titleModifier ->
            Text(
                text = cursor?.let { dateTimeText(it, region) } ?: stringResource(R.string.chart_last),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmallEmphasized,
                modifier = titleModifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap)) {
            items(events) { event ->
                LegendRow {
                    EventIcon(event)
                    LegendText(event.name(), Modifier.weight(1f))
                }
            }
            items(rows) { row ->
                val value = row.valueAt(cursor)
                LegendRow {
                    LegendMark(value.mark)
                    LegendText(row.name, Modifier.weight(1f))
                    Text(
                        text = value.text,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
