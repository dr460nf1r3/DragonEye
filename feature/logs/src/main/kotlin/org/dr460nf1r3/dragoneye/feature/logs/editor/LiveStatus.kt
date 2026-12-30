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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState
import org.dr460nf1r3.dragoneye.core.logs.run.LiveState.Phase
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.logs.R
import kotlin.math.roundToInt

private val DOT = 10.dp

/** The state of the live tail. TalkBack reads a new phase, but not each new number of lines. */
@Composable
internal fun LiveStatus(
    live: LiveState,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dot = if (live.phase == Phase.OPEN) colors.primary else colors.outline
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(horizontal = MaterialTheme.spacing.itemGap),
    ) {
        Box(Modifier.size(DOT).background(dot, CircleShape))
        Row {
            Text(
                text = live.phase.text(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            live.rate?.let { rate ->
                Text(
                    text = stringResource(R.string.logs_live_rate, rateText(rate)),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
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
private fun rateText(rate: Double): String {
    val count = rate.roundToInt()
    return when {
        rate == 0.0 -> stringResource(R.string.logs_live_quiet)
        rate < 1 -> stringResource(R.string.logs_live_slow)
        else -> pluralStringResource(R.plurals.logs_live_lines, count, count)
    }
}
