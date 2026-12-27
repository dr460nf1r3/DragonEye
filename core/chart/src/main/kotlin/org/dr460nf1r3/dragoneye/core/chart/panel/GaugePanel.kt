package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import org.dr460nf1r3.dragoneye.core.chart.data.share
import org.dr460nf1r3.dragoneye.core.chart.draw.GaugeArc
import org.dr460nf1r3.dragoneye.core.chart.draw.drawGauge
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent

private val MINIMUM = DpSize(width = 100.dp, height = 100.dp)
private const val TEXT_WIDTH_SHARE = 0.5f
private const val TEXT_HEIGHT_SHARE = 0.3f

@Composable
internal fun GaugePanel(
    values: StableList<ReducedValue>,
    content: PanelContent.Gauge,
    modifier: Modifier = Modifier,
) {
    ValueGrid(values = values, orientation = content.orientation, minimum = MINIMUM, modifier = modifier) {
        value,
        size,
        ->
        val hasName = values.size > 1
        val diameter = minOf(a = size.width, b = size.height - if (hasName) NAME_HEIGHT else 0.dp)
        val space = DpSize(width = diameter * TEXT_WIDTH_SHARE, height = diameter * TEXT_HEIGHT_SHARE)
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.size(size)) {
            Gauge(value = value, content = content, space = space, modifier = Modifier.fillMaxWidth().weight(1f))
            if (hasName) ValueName(value.name, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Gauge(
    value: ReducedValue,
    content: PanelContent.Gauge,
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
            ranges = value.gaugeRanges(),
            hasRanges = content.hasThresholdMarkers,
            hasLabels = content.hasThresholdLabels,
        )
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) { drawGauge(gauge = arc, share = share, text = plotText, colors = colors) }
        ValueText(
            text = text,
            severity = value.severity,
            color = colors.text,
            style = rememberFittingStyle(StableList(listOf(text)), space),
        )
    }
}
