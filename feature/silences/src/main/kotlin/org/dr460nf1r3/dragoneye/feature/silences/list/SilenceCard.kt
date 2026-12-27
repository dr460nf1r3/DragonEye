package org.dr460nf1r3.dragoneye.feature.silences.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.PeriodMenu
import org.dr460nf1r3.dragoneye.feature.silences.component.rememberMomentFormat
import java.time.ZoneId

/** A tap on the card opens the silence. */
@Composable
internal fun SilenceCard(
    silence: Silence,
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
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
        ) {
            Description(silence, zone)
            Actions(isOver, onExtend = onExtend, onExpire = onExpire)
        }
    }
}

@Composable
private fun Description(
    silence: Silence,
    zone: ZoneId,
    modifier: Modifier = Modifier,
) {
    Column(modifier, Arrangement.spacedBy(8.dp)) {
        if (silence.isAcknowledgement) AcknowledgementMark()
        if (silence.comment.isNotBlank()) {
            Text(silence.comment, style = MaterialTheme.typography.titleMediumEmphasized)
        }
        Matchers(silence)
        Text(silence.period(zone), style = MaterialTheme.typography.bodyMedium)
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
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodMenu(
            text = stringResource(if (isOver) R.string.silences_repeat else R.string.silences_extend),
            onChoose = onExtend,
        )
        if (!isOver) TextButton(onExpire) { Text(stringResource(R.string.silences_expire)) }
    }
}

@Composable
private fun Silence.period(zone: ZoneId): String {
    val format = rememberMomentFormat(zone)
    val end = format.format(end)
    return when (state) {
        SilenceState.ACTIVE -> stringResource(R.string.silences_until, end)
        SilenceState.PENDING -> stringResource(R.string.silences_from_until, format.format(start), end)
        SilenceState.EXPIRED -> stringResource(R.string.silences_ended, end)
    }
}

@Composable
private fun AcknowledgementMark(modifier: Modifier = Modifier) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp, end = 12.dp, bottom = 4.dp),
        ) {
            Icon(painterResource(R.drawable.silences_check), contentDescription = null, Modifier.size(16.dp))
            Text(stringResource(R.string.silences_acknowledgement), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Matchers(
    silence: Silence,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier,
    ) {
        silence.matchers.forEach { matcher ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Text(
                    text = matcher.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
