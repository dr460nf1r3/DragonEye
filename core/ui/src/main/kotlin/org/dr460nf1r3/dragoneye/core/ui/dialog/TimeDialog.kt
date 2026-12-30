package org.dr460nf1r3.dragoneye.core.ui.dialog

import android.text.format.DateFormat
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.LocalTime

/** Asks for a time of the day, in the 12 or 24 hours of the phone. Material sets no space below a title of our own. */
@Composable
public fun TimeDialog(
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
            TextButton({ onChoose(LocalTime.of(clock.hour, clock.minute)) }) { Text(stringResource(R.string.ui_ok)) }
        },
        title = { Text(title, Modifier.padding(bottom = MaterialTheme.spacing.partGap)) },
        modifier = modifier,
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_cancel)) } },
    ) { TimePicker(clock) }
}
