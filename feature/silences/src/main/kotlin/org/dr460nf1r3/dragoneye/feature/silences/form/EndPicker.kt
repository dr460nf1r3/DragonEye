package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.time.TimeDialog
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import org.dr460nf1r3.dragoneye.core.ui.R as Texts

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
        TimeDialog(
            title = stringResource(R.string.silences_end_time),
            time = end.toLocalTime(),
            onChoose = { onChoose(date.atTime(it).atZone(end.zone)) },
            onDismiss = onDismiss,
        )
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
        dismissButton = { Choice(Texts.string.ui_cancel, onDismiss) },
        confirmButton = { Choice(Texts.string.ui_ok) { onNext(picked ?: date) } },
    ) { DatePicker(picker) }
}

@Composable
private fun Choice(
    text: Int,
    onClick: () -> Unit,
) {
    TextButton(onClick) { Text(stringResource(text)) }
}
