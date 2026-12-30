package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.PeriodMenu
import java.time.ZoneId
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** A tap on the card opens the silence. */
@Composable
internal fun SilenceCard(
    silence: Silence,
    isEndAssumed: Boolean,
    zone: ZoneId,
    onOpen: () -> Unit,
    onExtend: (SilencePeriod) -> Unit,
    onExpire: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOver = silence.state == SilenceState.EXPIRED
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = if (isOver) colors.surfaceContainerLow else colors.surfaceContainerHigh,
                contentColor = if (isOver) colors.onSurfaceVariant else colors.onSurface,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn {
            Description(silence, isEndAssumed, zone)
            Actions(isOver, onExtend = onExtend, onExpire = onExpire)
        }
    }
}

@Composable
private fun Description(
    silence: Silence,
    isEndAssumed: Boolean,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    Column(modifier, Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
        if (silence.isAcknowledgement) AcknowledgementMark()
        if (silence.comment.isNotBlank()) {
            Text(silence.comment, style = MaterialTheme.typography.titleMediumEmphasized)
        }
        Matchers(silence)
        Text(silence.period(isEndAssumed, zone), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(R.string.silences_by, silence.creator),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Actions(
    isOver: Boolean,
    onExtend: (SilencePeriod) -> Unit,
    onExpire: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChipRow(modifier) {
        PeriodMenu(
            text = stringResource(if (isOver) R.string.silences_repeat else R.string.silences_extend),
            onChoose = onExtend,
        )
        if (!isOver) OtherButton(stringResource(R.string.silences_expire), onExpire)
    }
}

@Composable
@ReadOnlyComposable
private fun Silence.period(
    isEndAssumed: Boolean,
    zone: ZoneId,
): String {
    val time = timeText(zone)
    val end = time.moment(end)
    return when (state) {
        SilenceState.ACTIVE -> stringResource(R.string.silences_until, end)
        SilenceState.PENDING -> stringResource(R.string.silences_from_until, time.moment(start), end)
        SilenceState.EXPIRED -> stringResource(endText(isEndAssumed), end)
    }
}

@StringRes
private fun endText(isAssumed: Boolean) = if (isAssumed) R.string.silences_ended_assumed else R.string.silences_ended

@Composable
private fun AcknowledgementMark(modifier: Modifier = Modifier) {
    val spacing = MaterialTheme.spacing
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = spacing.chipPadding, vertical = spacing.lineGap),
        ) {
            Icon(painterResource(Icons.drawable.ui_done), contentDescription = null, Modifier.size(16.dp))
            Text(stringResource(R.string.silences_acknowledgement), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Matchers(
    silence: Silence,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    ChipRow(modifier) {
        silence.matchers.forEach { matcher ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(
                    text = matcher.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = spacing.chipPadding, vertical = spacing.lineGap),
                )
            }
        }
    }
}
