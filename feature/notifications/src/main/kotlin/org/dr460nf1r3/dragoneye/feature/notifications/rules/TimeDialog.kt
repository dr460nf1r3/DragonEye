package org.dr460nf1r3.dragoneye.feature.notifications.rules

import android.text.format.DateFormat
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.feature.notifications.R
import java.time.LocalTime

@Composable
internal fun TimeDialog(
    title: String,
    time: LocalTime,
    onChoose: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clock =
        rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current),
        )
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({ onChoose(LocalTime.of(clock.hour, clock.minute)) }) {
                Text(stringResource(R.string.notifications_ok))
            }
        },
        title = { Text(title) },
        modifier = modifier,
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.notifications_cancel)) } },
    ) { TimePicker(clock) }
}
