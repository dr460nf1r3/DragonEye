package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.gaugeRanges
import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.isNamed
import org.dr460nf1r3.dragoneye.core.chart.data.share
import org.dr460nf1r3.dragoneye.core.chart.data.shareOf
import org.dr460nf1r3.dragoneye.core.chart.draw.GaugeArc
import org.dr460nf1r3.dragoneye.core.chart.draw.GaugeScene
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGauge
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList

private val MINIMUM = DpSize(width = 100.dp, height = 100.dp)
private const val TEXT_WIDTH_SHARE = 0.5f
private const val TEXT_HEIGHT_SHARE = 0.3f

// The line is below the value, and its size is a part of the space for the value.
private const val SPARKLINE_OFFSET = 0.85f
private const val SPARKLINE_WIDTH = 0.7f
private const val SPARKLINE_HEIGHT = 0.4f

@Composable
internal fun GaugePanel(
    values: StableList<ReducedValue>,
    content: PanelContent.Gauge,
    window: LongRange?,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    ValueGrid(
        values = values,
        orientation = content.orientation,
        minimum = MINIMUM,
        onPoint = onPoint,
        modifier = modifier,
    ) {
        value,
        size,
        ->
        val hasName = content.textMode.hasName(values.size, isNamed = values.first().isNamed)
        val diameter = minOf(a = size.width, b = size.height - if (hasName) NAME_HEIGHT else 0.dp)
        val space = DpSize(width = diameter * TEXT_WIDTH_SHARE, height = diameter * TEXT_HEIGHT_SHARE)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.size(size)) {
            Gauge(
                value = value,
                content = content,
                window = window,
                space = space,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            if (hasName) ValueName(value.name, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Gauge(
    value: ReducedValue,
    content: PanelContent.Gauge,
    window: LongRange?,
    space: DpSize,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val plotText = rememberPlotText()
    val text = value.shownText()
    val share by animateFloatAsState(value.share, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Gauge")
    val arc =
        GaugeArc(
            color = value.color,
            ranges = value.field.gaugeRanges(),
            hasRanges = content.hasThresholdMarkers,
            hasLabels = content.hasThresholdLabels,
            isCircle = content.isCircle,
            bar = content.bar,
            neutral = value.field.shareOf(content.neutral),
        )
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        SceneCanvas(
            scene = { GaugeScene(gauge = arc, size = size, text = plotText, colors = colors) },
            draw = { scene -> drawGauge(scene, share, colors) },
            modifier = Modifier.fillMaxSize(),
        )
        if (content.textMode.hasValue()) {
            ValueText(
                text = text,
                severity = value.severity,
                color = colors.text,
                style = rememberFittingStyle(StableList(listOf(text)), space),
            )
        }
        if (content.hasSparkline && value.samples.size > 1) {
            Sparkline(
                samples = StableList(value.samples),
                window = window,
                color = colors.colorOf(value.color),
                modifier =
                    Modifier
                        .offset(y = space.height * SPARKLINE_OFFSET)
                        .size(width = space.width * SPARKLINE_WIDTH, height = space.height * SPARKLINE_HEIGHT),
            )
        }
    }
}
