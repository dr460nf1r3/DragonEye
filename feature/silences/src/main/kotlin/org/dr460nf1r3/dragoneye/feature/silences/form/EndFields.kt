package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.label
import java.time.Instant
import java.time.ZoneId

/** The [start] is only for a silence that did not start yet. The [period] is null if the end is another time. */
@Composable
internal fun EndFields(
    end: Instant,
    period: SilencePeriod?,
    start: Instant?,
    zone: ZoneId,
    isTooEarly: Boolean,
    onChange: (Instant) -> Unit,
    onEndAfter: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val time = timeText(zone)
    Section(stringResource(R.string.silences_end), modifier) {
        start?.let { Text(stringResource(R.string.silences_starts, time.moment(it))) }
        Text(
            text = stringResource(R.string.silences_until, time.moment(end)),
            style = MaterialTheme.typography.titleLarge,
        )
        if (isTooEarly) ProblemText(R.string.silences_too_early)
        ChipRow {
            ConnectedChoice(options = SilencePeriod.entries, chosen = period, onChoose = onEndAfter) {
                stringResource(it.label)
            }
            OtherButton(
                text = stringResource(R.string.silences_other_end),
                onClick = { isChoosing = true },
                modifier = Modifier.heightIn(min = ConnectedButtonHeight),
            )
        }
    }
    if (isChoosing) {
        EndPicker(
            end = end.atZone(zone),
            onChoose = { chosen ->
                onChange(chosen.toInstant())
                isChoosing = false
            },
            onDismiss = { isChoosing = false },
        )
    }
}
