package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.PercentChange
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.percentChange
import org.dr460nf1r3.dragoneye.core.chart.data.shownText
import org.dr460nf1r3.dragoneye.core.chart.theme.StatColors
import org.dr460nf1r3.dragoneye.core.chart.theme.animated
import org.dr460nf1r3.dragoneye.core.chart.theme.gradientBackground
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.statColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

private const val SPARKLINE_SHARE = 0.4f
private const val TEXT_SHARE = 0.55f
private val PADDING = 12.dp
private val MINIMUM = DpSize(width = 104.dp, height = 72.dp)

private const val WIDE_RATIO = 2.5f
private const val NAME_WIDTH_SHARE = 0.6f
private const val CHANGE_SHARE = 0.7f

/**
 * Ported from packages/grafana-ui/src/components/BigValue/BigValueLayout.tsx of Grafana 13.4.0 (Apache-2.0), but the
 * text has the largest style of the theme that fits.
 */
@Composable
internal fun StatPanel(
    values: StableList<ReducedValue>,
    content: PanelContent.Stat,
    window: LongRange?,
    onPoint: ((DataPoint) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val texts = StableList(values.map { it.shownText() })
    val hasName = content.textMode.hasName(values.size, isNamed = false)
    val nameHeight = if (hasName) NAME_HEIGHT else 0.dp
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
        val isWide = hasName && content.hasWideLayout && size.width / size.height > WIDE_RATIO
        val width = size.width - PADDING * 2
        val height = size.height * (if (content.hasSparkline) TEXT_SHARE else 1f) - PADDING
        val valueShare = if (content.percentChange == null) 1f else CHANGE_SHARE
        val space =
            if (isWide) {
                DpSize(width = width * (1 - NAME_WIDTH_SHARE) - MARK_WIDTH, height = height * valueShare)
            } else {
                DpSize(width = width - MARK_WIDTH, height = (height - nameHeight) * valueShare)
            }
        val style = rememberFittingStyle(texts, space)
        val line = Modifier.fillMaxWidth().fillMaxHeight(SPARKLINE_SHARE)
        val name = value.name.takeIf { hasName }
        val cell = Modifier.size(size)
        Stat(value = value, name = name, content = content, style = style, isWide = isWide, modifier = cell) { color ->
            Sparkline(
                samples = StableList(value.samples),
                window = window,
                color = color,
                modifier = line.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun Stat(
    value: ReducedValue,
    name: String?,
    content: PanelContent.Stat,
    style: TextStyle,
    isWide: Boolean,
    modifier: Modifier = Modifier,
    sparkline: @Composable BoxScope.(Color) -> Unit,
) {
    val colors = rememberChartColors().statColors(value, content.colorMode).animated()
    val inner = Modifier.fillMaxSize().padding(horizontal = PADDING, vertical = PADDING / 2)
    Box(modifier.clip(MaterialTheme.shapes.large).gradientBackground(colors.background)) {
        if (content.hasSparkline && value.samples.size > 1) sparkline(colors.line)
        if (isWide) {
            WideStat(value = value, content = content, style = style, colors = colors, modifier = inner)
        } else {
            Column(
                verticalArrangement = if (content.hasSparkline) Arrangement.Top else Arrangement.Center,
                horizontalAlignment = content.alignment(),
                modifier = inner,
            ) {
                name?.let { ValueName(it, colors.name) }
                StatValue(value = value, content = content, style = style, colors = colors)
            }
        }
    }
}

@Composable
private fun WideStat(
    value: ReducedValue,
    content: PanelContent.Stat,
    style: TextStyle,
    colors: StatColors,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = if (content.isCentered) CENTERED else Arrangement.SpaceBetween,
        verticalAlignment = if (content.hasSparkline) Alignment.Top else Alignment.CenterVertically,
        modifier = modifier,
    ) {
        ValueName(value.name, colors.name, Modifier.weight(NAME_WIDTH_SHARE, fill = !content.isCentered))
        StatValue(value = value, content = content, style = style, colors = colors)
    }
}

private fun PanelContent.Stat.alignment() = if (isCentered) Alignment.CenterHorizontally else Alignment.Start

private val CENTERED = Arrangement.spacedBy(PADDING, Alignment.CenterHorizontally)

@Composable
private fun StatValue(
    value: ReducedValue,
    content: PanelContent.Stat,
    style: TextStyle,
    colors: StatColors,
    modifier: Modifier = Modifier,
) {
    val percent = content.percentChange?.let { mode -> value.percentChange(mode) }
    Column(modifier, horizontalAlignment = content.alignment()) {
        if (content.textMode.hasValue()) {
            ValueText(
                text = value.shownText(),
                severity = value.severity?.takeIf { content.colorMode != ColorMode.NONE },
                color = colors.value,
                markColor = colors.value,
                style = style,
            )
        }
        percent?.let { change ->
            val isFilled = content.colorMode == ColorMode.BACKGROUND || content.colorMode == ColorMode.BACKGROUND_SOLID
            ChangeText(change = change, color = colors.value, isFilled = isFilled)
        }
    }
}

/** How much a value changed. On a [filled][isFilled] area its own colour could be impossible to see. */
@Composable
internal fun ChangeText(
    change: PercentChange,
    color: Color,
    isFilled: Boolean,
    modifier: Modifier = Modifier,
) {
    val own = change.severity?.takeUnless { isFilled }
    Text(
        text = change.shownText,
        color = own?.let { rememberChartColors().colorOf(it) } ?: color,
        style = MaterialTheme.typography.labelLargeEmphasized,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
internal fun ValueName(
    name: String,
    color: Color,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) {
    Text(
        text = name,
        color = color,
        style = MaterialTheme.typography.labelLarge,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** The height of a line with a name, which grows with the size of the font. */
internal val NAME_HEIGHT: Dp
    @Composable @ReadOnlyComposable
    get() =
        with(LocalDensity.current) {
            MaterialTheme.typography.labelLarge.lineHeight
                .toDp()
        }
