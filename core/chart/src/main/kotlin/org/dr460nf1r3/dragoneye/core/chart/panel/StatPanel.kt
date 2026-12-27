package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.chart.theme.statColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.TextMode

private const val SPARKLINE_SHARE = 0.4f
private const val TEXT_SHARE = 0.55f
private val PADDING = 12.dp
private val MINIMUM = DpSize(width = 104.dp, height = 72.dp)

/**
 * Ported from packages/grafana-ui/src/components/BigValue/BigValueLayout.tsx of Grafana 13.4.0 (Apache-2.0), but the
 * text has the largest style of the theme that fits.
 */
@Composable
internal fun StatPanel(
    values: StableList<ReducedValue>,
    content: PanelContent.Stat,
    window: LongRange?,
    modifier: Modifier = Modifier,
) {
    val texts = StableList(values.map { it.shownText() })
    val hasName = content.textMode.hasName(values.size)
    val nameHeight = if (hasName) NAME_HEIGHT else 0.dp
    ValueGrid(values = values, orientation = content.orientation, minimum = MINIMUM, modifier = modifier) {
        value,
        size,
        ->
        val space =
            DpSize(
                width = size.width - PADDING * 2 - MARK_WIDTH,
                height = size.height * (if (content.hasSparkline) TEXT_SHARE else 1f) - nameHeight - PADDING,
            )
        val style = rememberFittingStyle(texts, space)
        val line = Modifier.fillMaxWidth().fillMaxHeight(SPARKLINE_SHARE)
        val cell = Modifier.size(size)
        Stat(value = value, hasName = hasName, content = content, style = style, modifier = cell) { color ->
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
    hasName: Boolean,
    style: TextStyle,
    content: PanelContent.Stat,
    modifier: Modifier = Modifier,
    sparkline: @Composable BoxScope.(Color) -> Unit,
) {
    val colors = rememberChartColors().statColors(value, content.colorMode)
    Box(modifier.clip(MaterialTheme.shapes.large).background(colors.background)) {
        if (content.hasSparkline && value.samples.size > 1) sparkline(colors.line)
        Column(
            verticalArrangement = if (content.hasSparkline) Arrangement.Top else Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = PADDING, vertical = PADDING / 2),
        ) {
            if (hasName) ValueName(value.name, colors.name)
            if (content.textMode.hasValue()) {
                ValueText(
                    text = value.shownText(),
                    severity = value.severity?.takeIf { content.colorMode != ColorMode.NONE },
                    color = colors.value,
                    markColor = colors.value,
                    style = style,
                )
            }
        }
    }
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

// With one value the title of the panel already has the name.
private fun TextMode.hasName(count: Int): Boolean =
    when (this) {
        TextMode.AUTO -> count > 1
        TextMode.VALUE_AND_NAME, TextMode.NAME -> true
        TextMode.VALUE, TextMode.NONE -> false
    }

private fun TextMode.hasValue(): Boolean =
    when (this) {
        TextMode.AUTO, TextMode.VALUE, TextMode.VALUE_AND_NAME -> true
        TextMode.NAME, TextMode.NONE -> false
    }
