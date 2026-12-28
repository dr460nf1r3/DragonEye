package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.rememberSeverityOutline
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val MAX_LINES = 3

/** A line above the data that says why the panel can differ from Grafana. */
@Composable
internal fun PanelNotice(
    text: String,
    severity: Severity,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(bottom = MaterialTheme.spacing.lineGap),
    ) {
        SeverityIcon(severity)
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            maxLines = MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The shape of a [severity], so its colour is not the only sign. A change morphs it. On a filled area it needs another
 * [color].
 */
@Composable
internal fun SeverityIcon(
    severity: Severity,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    val outline = rememberSeverityOutline(severity)
    val ownColor by animateColorAsState(
        targetValue = rememberChartColors().colorOf(severity),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "Severity",
    )
    Canvas(modifier.size(10.dp)) { drawPath(outline(size), color.takeOrElse { ownColor }) }
}
