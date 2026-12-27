package org.dr460nf1r3.dragoneye.feature.silences.form

import android.text.format.DateFormat
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Asks for the date and then for the time. */
@Composable
internal fun EndPicker(
    end: ZonedDateTime,
    onChoose: (ZonedDateTime) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val date = chosen
    if (date == null) {
        DateStep(end.toLocalDate(), onNext = { chosen = it }, onDismiss = onDismiss)
    } else {
        TimeStep(end.toLocalTime(), onNext = { onChoose(date.atTime(it).atZone(end.zone)) }, onDismiss)
    }
}

// The picker counts in days of UTC, whatever the time zone of the phone is.
@Composable
private fun DateStep(
    date: LocalDate,
    onNext: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberDatePickerState(initialSelectedDateMillis = TimeUnit.DAYS.toMillis(date.toEpochDay()))
    val picked = picker.selectedDateMillis?.let { LocalDate.ofEpochDay(TimeUnit.MILLISECONDS.toDays(it)) }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        dismissButton = { Choice(R.string.silences_cancel, onDismiss) },
        confirmButton = { Choice(R.string.silences_ok) { onNext(picked ?: date) } },
    ) { DatePicker(picker) }
}

@Composable
private fun TimeStep(
    time: LocalTime,
    onNext: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val picker = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = is24Hour)
    TimePickerDialog(
        title = { Text(stringResource(R.string.silences_end_time)) },
        onDismissRequest = onDismiss,
        dismissButton = { Choice(R.string.silences_cancel, onDismiss) },
        confirmButton = { Choice(R.string.silences_ok) { onNext(LocalTime.of(picker.hour, picker.minute)) } },
    ) { TimePicker(picker) }
}

@Composable
private fun Choice(
    text: Int,
    onClick: () -> Unit,
) {
    TextButton(onClick) { Text(stringResource(text)) }
}
