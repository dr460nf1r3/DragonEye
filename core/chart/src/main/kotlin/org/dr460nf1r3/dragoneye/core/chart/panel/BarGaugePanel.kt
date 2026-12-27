package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.gaugeRanges
import org.dr460nf1r3.dragoneye.core.chart.data.share
import org.dr460nf1r3.dragoneye.core.chart.draw.BarShape
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBarGauge
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation

private const val VALUE_WIDTH_SHARE = 0.35f
private const val MAX_VALUE_HEIGHT_SHARE = 0.4f
private val VALUE_HEIGHT = 32.dp
private val HORIZONTAL_MINIMUM = DpSize(width = 0.dp, height = 52.dp)
private val VERTICAL_MINIMUM = DpSize(width = 56.dp, height = 0.dp)

/** Ported from packages/grafana-ui/src/components/BarGauge/BarGauge.tsx of Grafana 13.4.0 (Apache-2.0). */
@Composable
internal fun BarGaugePanel(
    values: StableList<ReducedValue>,
    content: PanelContent.BarGauge,
    modifier: Modifier = Modifier,
) {
    val texts = StableList(values.map { it.shownText() })
    BoxWithConstraints(modifier) {
        val isVertical =
            when (content.orientation) {
                Orientation.AUTO -> maxWidth > maxHeight
                Orientation.HORIZONTAL -> false
                Orientation.VERTICAL -> true
            }
        ValueGrid(
            values = values,
            orientation = if (isVertical) Orientation.VERTICAL else Orientation.HORIZONTAL,
            minimum = if (isVertical) VERTICAL_MINIMUM else HORIZONTAL_MINIMUM,
        ) { value, size ->
            val space = valueSpace(size, isVertical)
            val style = rememberFittingStyle(texts, space.copy(width = space.width - MARK_WIDTH))
            if (isVertical) {
                VerticalBar(
                    value = value,
                    text = value.shownText(),
                    content = content,
                    style = style,
                    modifier = Modifier.size(size),
                )
            } else {
                HorizontalBar(
                    value = value,
                    text = value.shownText(),
                    content = content,
                    style = style,
                    valueWidth = space.width,
                    modifier = Modifier.size(size),
                )
            }
        }
    }
}

private fun valueSpace(
    size: DpSize,
    isVertical: Boolean,
): DpSize =
    if (isVertical) {
        DpSize(width = size.width, height = minOf(a = VALUE_HEIGHT, b = size.height * MAX_VALUE_HEIGHT_SHARE))
    } else {
        DpSize(width = size.width * VALUE_WIDTH_SHARE, height = VALUE_HEIGHT)
    }

@Composable
private fun VerticalBar(
    value: ReducedValue,
    text: String,
    content: PanelContent.BarGauge,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        ValueText(text = text, severity = value.severity, color = colors.text, style = style)
        Bar(
            value = value,
            content = content,
            isVertical = true,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp),
        )
        ValueName(value.name, colors.quietText)
    }
}

@Composable
private fun HorizontalBar(
    value: ReducedValue,
    text: String,
    content: PanelContent.BarGauge,
    style: TextStyle,
    valueWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Column(modifier = modifier) {
        ValueName(value.name, colors.quietText)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            Bar(
                value = value,
                content = content,
                isVertical = false,
                modifier = Modifier.weight(1f).heightIn(max = MAX_BAR_HEIGHT).fillMaxHeight(),
            )
            Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.widthIn(max = valueWidth)) {
                ValueText(text = text, severity = value.severity, color = colors.text, style = style)
            }
        }
    }
}

private val MAX_BAR_HEIGHT = 32.dp

@Composable
private fun Bar(
    value: ReducedValue,
    content: PanelContent.BarGauge,
    isVertical: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val share by animateFloatAsState(value.share, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Bar")
    val bar =
        BarShape(color = value.color, ranges = value.gaugeRanges(), mode = content.displayMode, isVertical = isVertical)
    Canvas(modifier) { drawBarGauge(bar, share, colors) }
}
