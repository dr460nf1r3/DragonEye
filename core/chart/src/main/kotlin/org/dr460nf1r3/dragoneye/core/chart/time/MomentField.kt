package org.dr460nf1r3.dragoneye.core.chart.time

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

private enum class Picker { DATE, TIME }

/** Two buttons, for the date and for the clock of one [moment]. The [label] says what the moment is. */
@Composable
public fun MomentField(
    label: String,
    moment: ZonedDateTime,
    onChange: (ZonedDateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val time = timeText(moment.zone)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.headingGap), modifier = modifier) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        ChipRow {
            FilledTonalButton(onClick = { picker = Picker.DATE }) {
                Text(time.date(moment.toInstant()))
            }
            FilledTonalButton(onClick = { picker = Picker.TIME }) {
                Text(time.clock(moment.toInstant()))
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
                state.selectedDateMillis?.let {
                    onChoose(LocalDate.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC))
                }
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
    title: String,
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
        title = { Text(title) },
        dismissButton = { CancelButton(onDismiss) },
    ) {
        TimePicker(state)
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.chart_ok)) }
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(stringResource(R.string.chart_cancel)) }
}
