package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.NumberCardState
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.hasName
import org.dr460nf1r3.dragoneye.core.chart.data.hasValue
import org.dr460nf1r3.dragoneye.core.chart.data.percentChange
import org.dr460nf1r3.dragoneye.core.chart.data.worst
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.chart.theme.cardColors
import org.dr460nf1r3.dragoneye.core.chart.theme.plainColorOf
import org.dr460nf1r3.dragoneye.core.chart.theme.rememberChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The severity cards of the alerts have a mark of the same size.
private val MARK_SIZE = 28.dp
private const val LONG_TEXT_LINES = 2

/** The colours of a number card. The [value] is only for a colour that the dashboard gives and that is no state. */
internal data class NumberColors(
    val text: Color,
    val quietText: Color,
    val value: Color,
    val line: Color,
    val isFilled: Boolean,
)

/**
 * One value in the style of the severity cards of the alerts, or a list of several values. Their number is only known
 * after the query, so a list has the same height and ends with the number of the values without space.
 */
@Composable
internal fun Numbers(
    values: StableList<ReducedValue>,
    content: PanelContent.Stat,
    window: LongRange?,
    card: NumberCardState,
    modifier: Modifier = Modifier,
) {
    val leading = values.leading()
    val chart = rememberChartColors()
    val container = chart.cardColors(leading, content.colorMode)
    SideEffect { card.container = container }
    DisposableEffect(card) { onDispose { card.container = null } }
    val text = LocalContentColor.current
    val colors =
        NumberColors(
            text = text,
            quietText = if (container == null) chart.quietText else text,
            value = if (container == null) chart.plainColorOf(leading, content.colorMode) else text,
            line = if (container == null) chart.colorOf(leading.color) else text,
            isFilled = container != null,
        )
    if (values.size == 1) {
        Number(value = leading, content = content, window = window, colors = colors, modifier = modifier)
    } else {
        FittingRows(
            count = values.size,
            more = { shown ->
                val states = values.drop(shown).map { it.stateIn(content) }
                val hidden = values.size - shown
                MoreItems(hidden, worst = states.worst(), filledColor = text.takeIf { colors.isFilled })
            },
            modifier = modifier,
        ) { index -> NumberRow(value = values[index], content = content, colors = colors) }
    }
}

// The card has the colour of the worst state, because the other values have only a small mark.
private fun List<ReducedValue>.leading(): ReducedValue {
    val known = filterNot { it.isMissing }.ifEmpty { this }
    val worst = known.map { it.severity }.worst()
    return known.firstOrNull { it.severity == worst } ?: known.first()
}

private val ReducedValue.isMissing: Boolean get() = display.text.isEmpty()

private fun ReducedValue.stateIn(content: PanelContent.Stat): Severity? =
    severity.takeIf { content.colorMode != ColorMode.NONE && !isMissing }

@Composable
private fun ReducedValue.textIn(mode: TextMode): String =
    when (mode) {
        TextMode.AUTO, TextMode.VALUE, TextMode.VALUE_AND_NAME -> shownText()
        TextMode.NAME -> name
        TextMode.NONE -> ""
    }

@Composable
private fun Number(
    value: ReducedValue,
    content: PanelContent.Stat,
    window: LongRange?,
    colors: NumberColors,
    modifier: Modifier = Modifier,
) {
    val text = value.textIn(content.textMode)
    val state = value.stateIn(content)
    val hasName = content.textMode == TextMode.VALUE_AND_NAME
    val change = content.percentChange?.let { value.percentChange(it) }
    BoxWithConstraints(modifier) {
        val lines = NAME_HEIGHT * listOf(hasName, change != null).count { it }
        val mark = if (state == null) 0.dp else MARK_SIZE + MaterialTheme.spacing.iconGap
        val space = DpSize(width = maxWidth - mark, height = maxHeight - lines)
        val style = rememberFittingStyle(StableList(listOf(text)), space, MaterialTheme.typography.numberStyles())
        Column {
            if (hasName) ValueName(value.name, colors.quietText)
            if (value.isMissing && content.textMode.hasValue()) {
                MissingNumber(text, color = colors.quietText)
            } else {
                NumberLine(text = text, state = state, color = colors.value, style = style)
            }
            change?.let { ChangeText(change = it, color = colors.value, isFilled = colors.isFilled) }
            if (content.hasSparkline && value.samples.size > 1) Trend(value, window, colors.line)
        }
    }
}

@Composable
private fun NumberLine(
    text: String,
    state: Severity?,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.heightIn(min = numberHeight),
    ) {
        state?.let { StatusMark(it, contentDescription = null, size = MARK_SIZE) }
        Text(
            text = text,
            color = color,
            style = style,
            maxLines = LONG_TEXT_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The [text] at the place of a number, for a card that has none. */
@Composable
internal fun MissingNumber(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(modifier) {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.heightIn(min = numberHeight)) {
            Text(
                text = text,
                color = color,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val numberHeight: Dp
    @Composable @ReadOnlyComposable
    get() =
        with(LocalDensity.current) {
            MaterialTheme.typography.headlineMediumEmphasized.lineHeight
                .toDp()
        }

// The space below the number is low, so the line also uses the padding of the card.
@Composable
private fun ColumnScope.Trend(
    value: ReducedValue,
    window: LongRange?,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Sparkline(
        samples = StableList(value.samples),
        window = window,
        color = color,
        modifier = modifier.weight(1f).fillMaxWidth().intoPadding(MaterialTheme.spacing.cardPadding),
    )
}

private fun Modifier.intoPadding(padding: Dp): Modifier =
    layout { measurable, constraints ->
        val more = padding.roundToPx()
        val width = constraints.maxWidth + 2 * more
        val height = constraints.maxHeight + more
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height),
            )
        layout(width = constraints.maxWidth, height = constraints.maxHeight) { placeable.place(x = -more, y = 0) }
    }

@Composable
private fun NumberRow(
    value: ReducedValue,
    content: PanelContent.Stat,
    colors: NumberColors,
    modifier: Modifier = Modifier,
) {
    val mode = content.textMode
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        value.stateIn(content)?.let {
            SeverityIcon(it, color = if (colors.isFilled) colors.text else Color.Unspecified)
        }
        val name = if (mode.hasName(count = 2, isNamed = false)) value.name else ""
        ValueName(name, colors.quietText, Modifier.weight(1f))
        if (mode.hasValue()) {
            Text(
                text = value.shownText(),
                color = colors.text,
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
