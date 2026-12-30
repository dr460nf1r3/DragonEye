package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.barRanges
import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.isNamed
import org.dr460nf1r3.dragoneye.core.chart.data.share
import org.dr460nf1r3.dragoneye.core.chart.draw.BarScene
import org.dr460nf1r3.dragoneye.core.chart.draw.BarShape
import org.dr460nf1r3.dragoneye.core.chart.draw.drawBarGauge
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.NamePlacement
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val VALUE_WIDTH_SHARE = 0.35f
private const val NAME_WIDTH_SHARE = 0.4f
private const val MAX_VALUE_HEIGHT_SHARE = 0.4f
private val VALUE_HEIGHT = 32.dp
private val LOWEST_ROW = 44.dp
private val VERTICAL_MINIMUM = DpSize(width = 56.dp, height = 0.dp)

/** Ported from packages/grafana-ui/src/components/BarGauge/BarGauge.tsx of Grafana 13.4.0 (Apache-2.0). */
@Composable
internal fun BarGaugePanel(
    values: StableList<ReducedValue>,
    content: PanelContent.BarGauge,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val texts = StableList(values.map { it.shownText() })
    val names = content.namePlacement(values)
    val line = NAME_HEIGHT
    val nameHeight = if (names == NamePlacement.TOP) line else 0.dp
    val horizontalMinimum = DpSize(width = 0.dp, height = maxOf(a = LOWEST_ROW, b = line * 2))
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
            minimum = if (isVertical) VERTICAL_MINIMUM else horizontalMinimum,
            onPoint = onPoint,
        ) { value, size ->
            val space = valueSpace(size, isVertical, nameHeight)
            val style = rememberFittingStyle(texts, space.copy(width = space.width - MARK_WIDTH))
            if (isVertical) {
                VerticalBar(
                    value = value,
                    text = value.shownText(),
                    content = content,
                    style = style,
                    hasName = names != NamePlacement.HIDDEN,
                    modifier = Modifier.size(size),
                )
            } else {
                HorizontalBar(
                    value = value,
                    text = value.shownText(),
                    content = content,
                    style = style,
                    names = names,
                    valueWidth = space.width,
                    modifier = Modifier.size(size),
                )
            }
        }
    }
}

// The lowest row has space for the name above the bar.
private fun PanelContent.BarGauge.namePlacement(values: List<ReducedValue>): NamePlacement =
    when {
        !textMode.hasName(values.size, isNamed = values.first().isNamed) -> NamePlacement.HIDDEN
        namePlacement == NamePlacement.AUTO -> NamePlacement.TOP
        else -> namePlacement
    }

private fun PanelContent.BarGauge.hasValue() = valueMode != ValueMode.HIDDEN && textMode.hasValue()

private fun ChartColors.barTextColor(
    value: ReducedValue,
    content: PanelContent.BarGauge,
): Color = if (content.valueMode == ValueMode.COLOR) textColorOf(value.color) else text

private fun valueSpace(
    size: DpSize,
    isVertical: Boolean,
    nameHeight: Dp,
): DpSize =
    if (isVertical) {
        DpSize(width = size.width, height = minOf(a = VALUE_HEIGHT, b = size.height * MAX_VALUE_HEIGHT_SHARE))
    } else {
        DpSize(width = size.width * VALUE_WIDTH_SHARE, height = minOf(a = VALUE_HEIGHT, b = size.height - nameHeight))
    }

@Composable
private fun VerticalBar(
    value: ReducedValue,
    text: String,
    content: PanelContent.BarGauge,
    style: TextStyle,
    hasName: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        if (content.hasValue()) {
            ValueText(
                text = text,
                severity = value.severity,
                color = colors.barTextColor(value, content),
                style = style,
            )
        }
        Bar(
            value = value,
            content = content,
            isVertical = true,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = MaterialTheme.spacing.lineGap),
        )
        if (hasName) ValueName(value.name, colors.quietText)
    }
}

@Composable
private fun HorizontalBar(
    value: ReducedValue,
    text: String,
    content: PanelContent.BarGauge,
    style: TextStyle,
    names: NamePlacement,
    valueWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    Column(verticalArrangement = Arrangement.Center, modifier = modifier) {
        if (names == NamePlacement.TOP) ValueName(value.name, colors.quietText)
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = MAX_BAR_HEIGHT),
        ) {
            if (names == NamePlacement.LEFT) {
                ValueName(
                    name = value.name,
                    color = colors.quietText,
                    modifier = Modifier.weight(NAME_WIDTH_SHARE),
                    align = TextAlign.End,
                )
            }
            Bar(
                value = value,
                content = content,
                isVertical = false,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            if (content.hasValue()) {
                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.widthIn(max = valueWidth)) {
                    ValueText(
                        text = text,
                        severity = value.severity,
                        color = colors.barTextColor(value, content),
                        style = style,
                    )
                }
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
    val bar =
        BarShape(
            color = value.color,
            ranges = value.field.barRanges(),
            mode = content.displayMode,
            isVertical = isVertical,
            hasTrack = content.hasUnfilledArea,
        )
    AnimatedBar(bar = bar, share = value.share, modifier = modifier)
}

@Composable
internal fun AnimatedBar(
    bar: BarShape,
    share: Float,
    modifier: Modifier = Modifier,
) {
    val colors = rememberChartColors()
    val shown by animateFloatAsState(share, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Bar")
    SceneCanvas(
        scene = { BarScene(bar, colors, scope = this) },
        draw = { scene -> drawBarGauge(scene, shown, colors) },
        modifier = modifier,
    )
}
