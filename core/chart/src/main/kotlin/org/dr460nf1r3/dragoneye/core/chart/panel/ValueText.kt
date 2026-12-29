package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.format.text
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The text of a value. An empty one would look like a mistake. */
@Composable
internal fun ReducedValue.shownText(): String = display.text.ifEmpty { stringResource(R.string.chart_no_data) }

internal val ReducedValue.severity: Severity? get() = (color as? ChartColor.Meaning)?.severity

/** A large value. The shape next to it says the meaning of its colour, and has the [markColor]. */
@Composable
internal fun ValueText(
    text: String,
    severity: Severity?,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    markColor: Color = Color.Unspecified,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MARK_SPACE),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        severity?.let { SeverityIcon(it, color = markColor) }
        Text(text = text, color = color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun rememberFittingStyle(
    texts: StableList<String>,
    space: DpSize,
    styles: StableList<TextStyle> = MaterialTheme.typography.valueStyles(),
): TextStyle {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(texts, space, styles, density) {
        styles.fitting(texts = texts, space = space, measurer = measurer, density = density)
    }
}

private val MARK_SPACE = 8.dp

/** The space that the shape takes from the text. */
internal val MARK_WIDTH = 10.dp + MARK_SPACE
