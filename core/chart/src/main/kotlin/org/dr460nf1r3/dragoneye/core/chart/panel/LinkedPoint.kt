package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint

/** A touch gives the [point] to [onPoint]. Nothing changes if one of them is missing. */
@Composable
internal fun Modifier.opens(
    point: DataPoint?,
    onPoint: ((DataPoint) -> Unit)?,
): Modifier =
    if (point == null || onPoint == null) {
        this
    } else {
        clickable(onClickLabel = stringResource(R.string.chart_show_links)) { onPoint(point) }
    }

/** Shows that a touch on a value opens its links. */
@Composable
internal fun LinkMark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    Icon(
        painter = painterResource(R.drawable.chart_link),
        contentDescription = contentDescription,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(MARK_SIZE),
    )
}

private val MARK_SIZE = 16.dp
