package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.ui.dialog.DateDialog
import org.dr460nf1r3.dragoneye.core.ui.dialog.TimeDialog
import java.time.LocalDate
import java.time.ZonedDateTime

/** Asks for the date and then for the time, which has the [title]. */
@Composable
internal fun MomentPicker(
    title: String,
    moment: ZonedDateTime,
    onChoose: (ZonedDateTime) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val date = chosen
    if (date == null) {
        DateDialog(moment.toLocalDate(), onChoose = { chosen = it }, onDismiss = onDismiss)
    } else {
        TimeDialog(
            title = title,
            time = moment.toLocalTime(),
            onChoose = { onChoose(date.atTime(it).atZone(moment.zone)) },
            onDismiss = onDismiss,
        )
    }
}
