package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
internal fun AbsoluteTime(
    period: TimeRange,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    var start by rememberSaveable { mutableLongStateOf(period.start.toEpochMilli()) }
    var end by rememberSaveable { mutableLongStateOf(period.end.toEpochMilli()) }
    val window = CustomPeriod(start = start.atZone(zone), end = end.atZone(zone)).toWindow()
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap), modifier = modifier) {
        MomentField(
            stringResource(R.string.chart_from),
            start.atZone(zone),
            onChange = { start = it.toInstant().toEpochMilli() },
        )
        MomentField(
            stringResource(R.string.chart_to),
            end.atZone(zone),
            onChange = { end = it.toInstant().toEpochMilli() },
        )
        Text(
            text = stringResource(R.string.chart_zone, zone.id),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (window == null) {
            Text(
                text = stringResource(R.string.chart_wrong_order),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = { window?.let(onChoose) },
            enabled = window != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.chart_apply))
        }
    }
}

private fun Long.atZone(zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(this).atZone(zone)
