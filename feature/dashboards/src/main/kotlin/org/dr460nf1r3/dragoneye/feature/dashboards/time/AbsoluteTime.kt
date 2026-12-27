package org.dr460nf1r3.dragoneye.feature.dashboards.time

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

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
        Moment(R.string.dashboards_from, start.atZone(zone), onChange = { start = it.toInstant().toEpochMilli() })
        Moment(R.string.dashboards_to, end.atZone(zone), onChange = { end = it.toInstant().toEpochMilli() })
        Text(
            text = stringResource(R.string.dashboards_zone, zone.id),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (window == null) {
            Text(
                text = stringResource(R.string.dashboards_wrong_order),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Button(
            onClick = { window?.let(onChoose) },
            enabled = window != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.dashboards_apply))
        }
    }
}

private fun Long.atZone(zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(this).atZone(zone)

private enum class Picker { DATE, TIME }

@Composable
private fun Moment(
    @StringRes label: Int,
    moment: ZonedDateTime,
    onChange: (ZonedDateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.headingGap), modifier = modifier) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        ChipRow {
            FilledTonalButton(onClick = { picker = Picker.DATE }) {
                Text(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(moment))
            }
            FilledTonalButton(onClick = { picker = Picker.TIME }) {
                Text(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(moment))
            }
        }
    }
    val close = { picker = null }
    when (picker) {
        Picker.DATE -> DateDialog(moment.toLocalDate(), onDismiss = close) { onChange(moment.with(it)) }
        Picker.TIME -> TimeDialog(moment.toLocalTime(), label, onDismiss = close) { onChange(moment.with(it)) }
        null -> Unit
    }
}

@Composable
private fun DateDialog(
    date: LocalDate,
    onDismiss: () -> Unit,
    onChoose: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            ConfirmButton {
                state.selectedDateMillis?.let { onChoose(it.atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }
        },
        dismissButton = { CancelButton(onDismiss) },
    ) {
        DatePicker(state)
    }
}

@Composable
private fun TimeDialog(
    time: LocalTime,
    @StringRes title: Int,
    onDismiss: () -> Unit,
    onChoose: (LocalTime) -> Unit,
) {
    val state =
        rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            ConfirmButton {
                onChoose(LocalTime.of(state.hour, state.minute))
                onDismiss()
            }
        },
        title = { Text(stringResource(title)) },
        dismissButton = { CancelButton(onDismiss) },
    ) {
        TimePicker(state)
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.dashboards_ok)) }
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.dashboards_cancel)) }
}
