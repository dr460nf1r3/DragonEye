package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Asks for one day. The caller closes the dialog after [onChoose]. */
@Composable
public fun DateDialog(
    date: LocalDate,
    onChoose: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = date.toPickerMillis())
    PickerDialog(
        onConfirm = { onChoose(state.selectedDateMillis?.toPickedDate() ?: date) },
        onDismiss = onDismiss,
        modifier = modifier,
    ) { DatePicker(state) }
}

/** Asks for the first and the last day of a period, which can be the same day. The caller closes the dialog. */
@Composable
public fun DateRangeDialog(
    title: String,
    first: LocalDate?,
    last: LocalDate?,
    onChoose: (first: LocalDate, last: LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = first?.toPickerMillis(),
            initialSelectedEndDateMillis = last?.toPickerMillis(),
        )
    val start = state.selectedStartDateMillis?.toPickedDate()
    val end = state.selectedEndDateMillis?.toPickedDate()
    PickerDialog(
        onConfirm = { start?.let { onChoose(it, end ?: it) } },
        onDismiss = onDismiss,
        modifier = modifier,
        isConfirmEnabled = start != null,
    ) {
        val spacing = MaterialTheme.spacing
        DateRangePicker(
            state = state,
            title = null,
            headline = {
                Text(title, Modifier.padding(horizontal = spacing.sheetMargin, vertical = spacing.partGap))
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PickerDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isConfirmEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = isConfirmEnabled) { Text(stringResource(R.string.ui_ok)) }
        },
        modifier = modifier,
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_cancel)) } },
        content = content,
    )
}

// The picker counts in days of UTC, whatever the time zone of the phone is.
private fun LocalDate.toPickerMillis(): Long = TimeUnit.DAYS.toMillis(toEpochDay())

private fun Long.toPickedDate(): LocalDate = LocalDate.ofEpochDay(TimeUnit.MILLISECONDS.toDays(this))
