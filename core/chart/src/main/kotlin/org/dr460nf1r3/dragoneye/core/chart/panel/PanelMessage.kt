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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val EXPLANATION_LINES = 3

/** Text in the middle of a panel that has nothing to draw. */
@Composable
public fun PanelMessage(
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

/**
 * Why a panel shows no data. The full screen [isLarge], so it has space for the whole [explanation]. The [content] is
 * below it.
 */
@Composable
public fun PanelMessage(
    severity: Severity,
    title: String,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    isLarge: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap, Alignment.CenterVertically),
        modifier = modifier.fillMaxSize(),
    ) {
        StatusMark(severity, contentDescription = null, size = 28.dp)
        Text(title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        if (explanation != null) {
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = if (isLarge) Int.MAX_VALUE else EXPLANATION_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        content()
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
