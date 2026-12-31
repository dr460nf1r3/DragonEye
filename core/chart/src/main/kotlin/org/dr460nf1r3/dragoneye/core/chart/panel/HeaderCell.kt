package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn
import org.dr460nf1r3.dragoneye.core.chart.data.TableColumn.Sorting
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle.Alignment
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import androidx.compose.ui.Alignment as Place

private const val HALF_TURN = 180f
private val ARROW_SIZE = 18.dp

/** The arrow with the gap before it. */
internal val ARROW_SPACE = 22.dp

/** The title of a [column] with the direction of its order. A tap changes the order if the user can choose one. */
@Composable
internal fun HeaderCell(
    column: TableColumn,
    onSort: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val sortable = if (onSort == null || column.name.isEmpty()) modifier else modifier.sortable(column, onSort)
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap, column.alignment.toPlace()),
        verticalAlignment = Place.CenterVertically,
        modifier = sortable.padding(CELL_PADDING),
    ) {
        Text(
            text = column.name,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (column.name.isNotEmpty()) column.sorting?.let { SortArrow(it) }
    }
}

@Composable
private fun SortArrow(sorting: Sorting) {
    val turn by animateFloatAsState(
        targetValue = if (sorting == Sorting.DESCENDING) 0f else HALF_TURN,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "direction of the order",
    )
    Icon(
        painter = painterResource(R.drawable.chart_sort),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(ARROW_SIZE).graphicsLayer { rotationZ = turn },
    )
}

@Composable
private fun Modifier.sortable(
    column: TableColumn,
    onSort: (String) -> Unit,
): Modifier {
    val state =
        when (column.sorting) {
            Sorting.ASCENDING -> stringResource(R.string.chart_sorted_ascending)
            Sorting.DESCENDING -> stringResource(R.string.chart_sorted_descending)
            null -> stringResource(R.string.chart_not_sorted)
        }
    return heightIn(min = TOUCH_SIZE)
        .semantics { stateDescription = state }
        .clickable(
            onClickLabel = stringResource(R.string.chart_change_order),
            role = Role.Button,
            onClick = { onSort(column.title) },
        )
}

private fun Alignment.toPlace(): Place.Horizontal =
    when (this) {
        Alignment.AUTO, Alignment.LEFT -> Place.Start
        Alignment.CENTER -> Place.CenterHorizontally
        Alignment.RIGHT -> Place.End
    }
