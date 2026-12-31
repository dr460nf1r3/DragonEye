package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.PanelTouch
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.TableCell
import org.dr460nf1r3.dragoneye.core.chart.data.shownTitle
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.layout.VisibleSizes
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.look.R as Look
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val VALUES_SHARE = 0.4f
private const val REASON_LINES = 3
private val TREND_HEIGHT = 64.dp

/** All values of a row in full length with their links, and the tables that belong to the row. */
@Composable
internal fun RowDetails(
    row: TableRow,
    content: PanelContent.Table,
    view: TableView,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tables = remember(row) { row.columns.flatMap { row.cellOf(it).tables } }
    ChoicePage(title = stringResource(R.string.chart_row), onClose = onClose, modifier = modifier) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
            modifier = if (tables.isEmpty()) Modifier else Modifier.heightAtMost(VALUES_SHARE),
        ) {
            items(row.columns.filterNot { it.hasTables }) { column ->
                CellDetails(name = column.title, cell = row.cellOf(column), view = view)
            }
        }
        if (tables.isNotEmpty()) {
            Calculated(
                row,
                view,
                calculate = { view.fieldsOf(tables) },
                modifier = Modifier.weight(1f, fill = false),
            ) { fields ->
                TablePanel(fields = fields, content = content.copy(hasHeader = true), view = view.withoutControl())
            }
        }
    }
}

// The choices of the user are for the columns of the large table.
private fun TableView.withoutControl(): TableView = copy(touch = touch?.copy(table = null))

@Composable
private fun CellDetails(
    name: String,
    cell: TableCell,
    view: TableView,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        CellFact(name, cell)
        rememberTrend(cell)?.takeIf { it.isNotEmpty() }?.let { samples ->
            Sparkline(
                samples = samples,
                window = view.window,
                color = rememberChartColors().colorOf(cell.color ?: ChartColor.Slot(0)),
                modifier = Modifier.fillMaxWidth().height(TREND_HEIGHT),
            )
        }
        VisibleSizes {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.chipGap)) {
                cell.links.forEachIndexed { index, link -> LinkButton(link, view.touch, isFirst = index == 0) }
            }
        }
    }
}

@Composable
private fun CellFact(
    name: String,
    cell: TableCell,
    modifier: Modifier = Modifier,
) {
    val value = cell.display.text.ifEmpty { stringResource(R.string.chart_no_data) }
    val spoken = stringResource(R.string.chart_series_value, name, value.withState(cell.color))
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.clearAndSetSemantics { contentDescription = spoken },
    ) {
        cell.color?.severity?.let { SeverityIcon(it, Modifier.padding(bottom = MaterialTheme.spacing.iconGap)) }
        Fact(name = name, value = value)
    }
}

@Composable
private fun LinkButton(
    link: ResolvedLink,
    touch: PanelTouch?,
    isFirst: Boolean,
    modifier: Modifier = Modifier,
) {
    val refused = link.target as? ResolvedLink.Target.Refused
    val open: () -> Unit = { touch?.run { onLink(link) } }
    val icon = link.target.icon
    Column(modifier) {
        if (isFirst) {
            SecondButton(
                text = link.shownTitle,
                onClick = open,
                isEnabled = refused == null,
                icon = icon,
                isOneLine = true,
            )
        } else {
            OtherButton(
                text = link.shownTitle,
                onClick = open,
                isEnabled = refused == null,
                icon = icon,
                isOneLine = true,
            )
        }
        if (refused != null) {
            Text(
                text = refused.reason(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = REASON_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The drawable for the kind of the target. */
public val ResolvedLink.Target.icon: Int
    @DrawableRes get() =
        when (this) {
            is ResolvedLink.Target.Browser -> Icons.drawable.ui_browser
            is ResolvedLink.Target.OneDashboard, is ResolvedLink.Target.Dashboards -> Icons.drawable.ui_dashboard
            is ResolvedLink.Target.Refused -> Look.drawable.look_info
        }

/** Why the app does not open the address. */
@Composable
@ReadOnlyComposable
public fun ResolvedLink.Target.Refused.reason(): String =
    if (address.isBlank()) {
        stringResource(R.string.chart_link_empty)
    } else {
        stringResource(R.string.chart_link_refused, address)
    }
