package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.visibleLabel
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.dialog.TimeDialog
import org.dr460nf1r3.dragoneye.core.ui.input.InputField
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.core.ui.label.Pill
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import org.dr460nf1r3.dragoneye.feature.alerts.R
import java.time.LocalTime
import java.time.ZoneId

@Composable
internal fun SilenceSheet(
    choice: SilenceChoice,
    zone: ZoneId,
    onSilence: (SilenceEnd, comment: String) -> Unit,
    onEdit: (ProfileId, Fingerprint) -> Unit,
    onCancel: () -> Unit,
) {
    ChoiceSheet(onDismiss = onCancel) { onClose ->
        SilenceForm(choice = choice, zone = zone, onSilence = onSilence, onEdit = onEdit, onClose = onClose)
    }
}

/** What the sheet shows. The button says the end, so the user can check it before the tap. */
@Composable
internal fun SilenceForm(
    choice: SilenceChoice,
    zone: ZoneId,
    onSilence: (SilenceEnd, comment: String) -> Unit,
    onEdit: (ProfileId, Fingerprint) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var period by rememberSaveable { mutableStateOf(SilencePeriod.ONE_HOUR) }
    var time by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    val end = time?.let { SilenceEnd.At(it.nextAfter(choice.openedAt, zone)) } ?: SilenceEnd.After(period)
    val shown = ShownTime(now = choice.openedAt, zone = zone).moment(end.from(choice.openedAt))
    val comment = rememberTextFieldState()
    val defaultComment = stringResource(R.string.alerts_default_comment)
    ChoiceForm(
        title = pluralStringResource(id = R.plurals.alerts_sheet_title, count = choice.matched, choice.matched),
        onClose = onClose,
        modifier = modifier,
    ) {
        Ends(
            period = period.takeIf { time == null },
            time = shown.takeIf { time != null },
            start = LocalTime.ofInstant(choice.openedAt + SilencePeriod.ONE_HOUR.duration, zone),
            onPeriod = { chosen ->
                period = chosen
                time = null
            },
            onTime = { time = it },
        )
        InputField(
            state = comment,
            label = stringResource(R.string.alerts_comment),
            placeholder = defaultComment,
            lineLimits = TextFieldLineLimits.Default,
        )
        when (choice) {
            is SilenceChoice.Shared -> {
                Hint(R.string.alerts_sheet_hint)
                LabelChips(Labels(choice.labels))
                if (choice.leftOut.isNotEmpty()) {
                    Hint(R.string.alerts_left_out_hint)
                    ChipRow { choice.leftOut.forEach { Pill(PillText(visibleLabel(it))) } }
                }
            }

            is SilenceChoice.Each -> {
                Hint(R.string.alerts_each_hint)
            }
        }
        MainButton(
            text = stringResource(R.string.alerts_silence_until, shown),
            onClick = { onSilence(end, comment.text.toString().ifBlank { defaultComment }) },
        )
        val single = choice as? SilenceChoice.Shared
        single?.alerts?.singleOrNull()?.let { alert ->
            SecondButton(
                text = stringResource(R.string.alerts_edit),
                onClick = { onEdit(single.profile, alert.fingerprint) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Hint(
    @StringRes text: Int,
) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@get:StringRes
internal val SilencePeriod.title: Int
    get() =
        when (this) {
            SilencePeriod.ONE_HOUR -> R.string.alerts_one_hour
            SilencePeriod.FOUR_HOURS -> R.string.alerts_four_hours
            SilencePeriod.ONE_DAY -> R.string.alerts_one_day
        }

// Exactly one of the period and the time is not null.
@Composable
private fun Ends(
    period: SilencePeriod?,
    time: String?,
    start: LocalTime,
    onPeriod: (SilencePeriod) -> Unit,
    onTime: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    ConnectedChoice(
        options = SilencePeriod.entries + null,
        chosen = period,
        onChoose = { chosen -> if (chosen == null) isPicking = true else onPeriod(chosen) },
        modifier = modifier,
        isFilled = true,
    ) { option ->
        when {
            option != null -> stringResource(option.title)
            time != null -> stringResource(R.string.alerts_until_time, time)
            else -> stringResource(R.string.alerts_choose_time)
        }
    }
    if (isPicking) {
        TimeDialog(
            title = stringResource(R.string.alerts_choose_time),
            time = start,
            onChoose = { chosen ->
                isPicking = false
                onTime(chosen)
            },
            onDismiss = { isPicking = false },
        )
    }
}
