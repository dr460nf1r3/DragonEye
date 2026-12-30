package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.DateDialog
import org.dr460nf1r3.dragoneye.core.ui.dialog.TimeDialog
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.LocalDate
import java.time.ZonedDateTime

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
        DateDialog(end.toLocalDate(), onChoose = { chosen = it }, onDismiss = onDismiss)
    } else {
        TimeDialog(
            title = stringResource(R.string.silences_end_time),
            time = end.toLocalTime(),
            onChoose = { onChoose(date.atTime(it).atZone(end.zone)) },
            onDismiss = onDismiss,
        )
    }
}
