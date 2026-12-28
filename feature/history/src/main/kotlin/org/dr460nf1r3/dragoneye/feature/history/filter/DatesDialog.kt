package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** One day is also a period. The picker then has no end. */
@Composable
internal fun DatesDialog(
    chosen: HistoryPeriod.Dates?,
    zone: ZoneId,
    onChoose: (HistoryPeriod.Dates) -> Unit,
    onDismiss: () -> Unit,
) {
    val state =
        rememberDateRangePickerState(
            initialSelectedStartDateMillis = chosen?.run { range.start.toPickerMillis(zone) },
            initialSelectedEndDateMillis = chosen?.run { range.end.toPickerMillis(zone) },
        )
    val first = state.selectedStartDateMillis
    val last = state.selectedEndDateMillis ?: first
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    if (first != null && last != null) {
                        val range = daysFrom(first = first.toPickedDate(), last = last.toPickedDate(), zone = zone)
                        onChoose(HistoryPeriod.Dates(range))
                    }
                    onDismiss()
                },
                enabled = first != null,
            ) {
                Text(stringResource(R.string.history_ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.history_cancel)) } },
    ) {
        DateRangePicker(
            state = state,
            title = null,
            headline = {
                Text(
                    text = stringResource(R.string.history_choose_dates),
                    modifier =
                        Modifier.padding(
                            horizontal = MaterialTheme.spacing.sheetMargin,
                            vertical = MaterialTheme.spacing.partGap,
                        ),
                )
            },
            modifier = Modifier.weight(1f),
        )
    }
}

/** The picker has each day as its start in UTC, in each time zone. */
internal fun Instant.toPickerMillis(zone: ZoneId): Long =
    atZone(zone)
        .toLocalDate()
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
        .toEpochMilli()

private fun Long.toPickedDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
