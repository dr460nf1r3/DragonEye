package org.dr460nf1r3.dragoneye.feature.logs.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import kotlin.math.roundToInt

private val DOT = 10.dp

/**
 * The state of the live tail in one line. TalkBack reads a new phase, but not each new number of lines. The width that
 * it asks for is the same for each text, so a new text never moves it to another row. The rate only gets the space that
 * the phase leaves, because the phase is more important.
 */
@Composable
internal fun LiveStatus(
    live: LiveState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.labelLarge.copy(color = colors.onSurfaceVariant)
    val dot = if (live.phase == Phase.OPEN) colors.primary else colors.outline
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.then(FixedNeed(pixelsOfLongestPhase(style))).padding(start = MaterialTheme.spacing.itemGap),
    ) {
        Box(Modifier.size(DOT).background(dot, CircleShape))
        Row {
            StatusText(
                text = live.phase.text(),
                spoken = live.phase.spoken(),
                style = style,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            live.rate?.let { rate ->
                StatusText(
                    text = stringResource(R.string.logs_live_rate, rateText(rate)),
                    spoken = spokenRate(rate),
                    style = style,
                    modifier = Modifier.weight(weight = 1f, fill = false),
                )
            }
        }
    }
}

@Composable
private fun StatusText(
    text: String,
    spoken: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { contentDescription = spoken },
    )
}

@Composable
private fun pixelsOfLongestPhase(style: TextStyle): Int {
    val measurer = rememberTextMeasurer()
    val text = Phase.entries.map { it.text() }.maxOf { measurer.measure(it, style).size.width }
    return text + with(LocalDensity.current) { (DOT + MaterialTheme.spacing.itemGap * 2).roundToPx() }
}

@Composable
@ReadOnlyComposable
private fun Phase.text(): String =
    when (this) {
        Phase.OFF -> ""
        Phase.CONNECTING -> stringResource(R.string.logs_live_connecting)
        Phase.NO_NETWORK -> stringResource(R.string.logs_live_no_network)
        Phase.OPEN -> stringResource(R.string.logs_live)
    }

@Composable
@ReadOnlyComposable
private fun Phase.spoken(): String =
    if (this == Phase.NO_NETWORK) stringResource(R.string.logs_live_no_network_spoken) else text()

@Composable
@ReadOnlyComposable
private fun rateText(rate: Double): String {
    val count = rate.roundToInt()
    return if (rate > 0 && rate < 1) {
        stringResource(R.string.logs_live_slow)
    } else {
        pluralStringResource(R.plurals.logs_live_lines, count, count)
    }
}

@Composable
@ReadOnlyComposable
private fun spokenRate(rate: Double): String {
    val count = rate.roundToInt()
    return when {
        rate == 0.0 -> stringResource(R.string.logs_live_quiet_spoken)
        rate < 1 -> stringResource(R.string.logs_live_slow_spoken)
        else -> pluralStringResource(R.plurals.logs_live_lines_spoken, count, count)
    }
}
