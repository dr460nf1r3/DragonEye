package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** Text in the middle of a panel that has nothing to draw. */
@Composable
internal fun PanelMessage(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().padding(MaterialTheme.spacing.itemGap)) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

/** A chart with its legend, or the message that there is no data. */
@Composable
internal fun ChartWithLegend(
    isEmpty: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (isEmpty) {
        PanelMessage(stringResource(R.string.chart_no_data), modifier)
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
            modifier = modifier,
            content = content,
        )
    }
}
