package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.silences.R
import java.time.Instant
import java.time.ZoneId

private enum class StartChoice(
    @StringRes val label: Int,
) {
    NOW(R.string.silences_start_now),
    OTHER(R.string.silences_other_time),
}

/** The [start] is null for now. The picker then opens at the [end], because the start must also be in the future. */
@Composable
internal fun StartFields(
    start: Instant?,
    end: Instant,
    zone: ZoneId,
    isTooEarly: Boolean,
    onChange: (Instant?) -> Unit,
    modifier: Modifier = Modifier,
) {
    MomentSection(
        title = R.string.silences_start,
        text =
            start?.let { stringResource(R.string.silences_starts, timeText(zone).moment(it)) }
                ?: stringResource(R.string.silences_starts_now),
        problem = R.string.silences_starts_too_early.takeIf { isTooEarly },
        picker = PickerContent(R.string.silences_start_time, start ?: end, zone),
        onChange = onChange,
        modifier = modifier,
    ) { openPicker ->
        ConnectedChoice(
            options = StartChoice.entries,
            chosen = if (start == null) StartChoice.NOW else StartChoice.OTHER,
            onChoose = { if (it == StartChoice.NOW) onChange(null) else openPicker() },
        ) { stringResource(it.label) }
    }
}
