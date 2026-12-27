package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.label
import org.dr460nf1r3.dragoneye.feature.silences.component.rememberMomentFormat
import java.time.Instant
import java.time.ZoneId

/** The [start] is only for a silence that did not start yet. */
@Composable
internal fun EndFields(
    end: Instant,
    start: Instant?,
    zone: ZoneId,
    isTooEarly: Boolean,
    onChange: (Instant) -> Unit,
    onEndAfter: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val format = rememberMomentFormat(zone)
    Column(modifier, Arrangement.spacedBy(4.dp)) {
        SectionHeading(R.string.silences_end)
        start?.let { Text(stringResource(R.string.silences_starts, format.format(it))) }
        Text(
            text = stringResource(R.string.silences_until, format.format(end)),
            style = MaterialTheme.typography.titleLarge,
        )
        if (isTooEarly) ProblemText(R.string.silences_too_early)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SilencePeriod.entries.forEach { period ->
                FilledTonalButton(onClick = { onEndAfter(period) }) { Text(stringResource(period.label)) }
            }
            OutlinedButton(onClick = { isChoosing = true }) { Text(stringResource(R.string.silences_other_end)) }
        }
    }
    if (isChoosing) {
        EndPicker(
            end = end.atZone(zone),
            onChoose = { chosen ->
                onChange(chosen.toInstant())
                isChoosing = false
            },
            onDismiss = { isChoosing = false },
        )
    }
}
