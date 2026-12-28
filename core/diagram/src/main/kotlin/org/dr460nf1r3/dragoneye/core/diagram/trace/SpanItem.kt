package org.dr460nf1r3.dragoneye.core.diagram.trace

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.mark.rememberMarkColors
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

internal const val MOST_STEPS = 5
private val BAR_HEIGHT = 4.dp
private val ERROR_MARK = 16.dp

/** The texts of a span, and a bar for its place in the whole trace. */
@Composable
internal fun SpanItem(
    scene: TraceScene,
    row: TraceRow,
    modifier: Modifier = Modifier,
) {
    val span = row.span
    val spacing = MaterialTheme.spacing
    val level = stringResource(R.string.diagram_level, row.depth + 1)
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.lineGap),
        modifier = modifier.semantics { stateDescription = level },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.iconGap)) {
            val label = if (row.depth > MOST_STEPS) listOf(span.service, level) else listOf(span.service)
            Text(
                text = label.filter(String::isNotEmpty).joinToString(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = scene.durationOf(span.duration),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.lineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (span.isError) {
                StatusMark(
                    severity = Severity.CRITICAL,
                    contentDescription = stringResource(R.string.diagram_error),
                    size = ERROR_MARK,
                )
            }
            Text(
                text = span.operation,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SpanBar(scene, span)
    }
}

@Composable
private fun SpanBar(
    scene: TraceScene,
    span: Span,
) {
    val trace = scene.trace
    val colors = rememberMarkColors()
    val color = colors.markOf(scene.colorOf(span.service))
    val length = trace.duration.coerceAtLeast(Double.MIN_VALUE)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.extraSmall),
    ) {
        val width = (span.duration / length * size.width).toFloat().coerceAtLeast(size.height)
        val left = ((span.start - trace.start) / length * size.width).toFloat()
        drawRoundRect(
            color = color,
            topLeft = Offset(x = left.coerceAtMost(size.width - width), y = 0f),
            size = Size(width = width, height = size.height),
            cornerRadius = CornerRadius(size.height / 2),
        )
    }
}
