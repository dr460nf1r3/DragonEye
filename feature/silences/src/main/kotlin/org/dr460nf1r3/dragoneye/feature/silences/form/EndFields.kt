package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.button.OtherButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedButtonHeight
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import org.dr460nf1r3.dragoneye.feature.silences.component.PeriodChoice
import java.time.Instant
import java.time.ZoneId

/** The [minutes] are the chosen duration, or null if the end is another time. */
@Composable
internal fun EndFields(
    end: Instant,
    minutes: Int?,
    zone: ZoneId,
    isTooEarly: Boolean,
    onChange: (Instant) -> Unit,
    onEndAfter: (SilencePeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentSection(
        title = R.string.silences_end,
        text = stringResource(R.string.silences_until, timeText(zone).moment(end)),
        problem = R.string.silences_too_early.takeIf { isTooEarly },
        picker = PickerContent(R.string.silences_end_time, end, zone),
        onChange = onChange,
        modifier = modifier,
    ) { openPicker ->
        ChipRow {
            PeriodChoice(minutes, onChoose = onEndAfter)
            OtherButton(
                text = stringResource(R.string.silences_other_time),
                onClick = openPicker,
                modifier = Modifier.heightIn(min = ConnectedButtonHeight),
            )
        }
    }
}
