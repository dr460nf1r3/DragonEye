package org.dr460nf1r3.dragoneye.feature.alerts.action

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.SilencePeriod
import org.dr460nf1r3.dragoneye.core.ui.label.LabelChips
import org.dr460nf1r3.dragoneye.core.ui.label.Labels
import org.dr460nf1r3.dragoneye.feature.alerts.R
import org.dr460nf1r3.dragoneye.feature.alerts.component.ShownTime
import org.dr460nf1r3.dragoneye.feature.alerts.component.moment
import java.time.LocalTime
import java.time.ZoneId

@Composable
internal fun SilenceSheet(
    choice: SilenceChoice,
    zone: ZoneId,
    onSilence: (SilenceEnd, comment: String) -> Unit,
    onEdit: (Fingerprint) -> Unit,
    onCancel: () -> Unit,
) {
    val sizes = setOf(SheetValue.Hidden, SheetValue.Expanded)
    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = sizes),
    ) {
        SilenceForm(choice = choice, zone = zone, onSilence = onSilence, onEdit = onEdit)
    }
}

/** What the sheet shows. The button says the end, so the user can check it before the tap. */
@Composable
internal fun SilenceForm(
    choice: SilenceChoice,
    zone: ZoneId,
    onSilence: (SilenceEnd, comment: String) -> Unit,
    onEdit: (Fingerprint) -> Unit,
    modifier: Modifier = Modifier,
) {
    var period by rememberSaveable { mutableStateOf(SilencePeriod.ONE_HOUR) }
    var time by rememberSaveable { mutableStateOf<LocalTime?>(null) }
    val end = time?.let { SilenceEnd.At(it.nextAfter(choice.openedAt, zone)) } ?: SilenceEnd.After(period)
    val shown = ShownTime(now = choice.openedAt, zone = zone).moment(end.from(choice.openedAt))
    val comment = rememberTextFieldState()
    val defaultComment = stringResource(R.string.alerts_default_comment)
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier =
            modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = pluralStringResource(id = R.plurals.alerts_sheet_title, count = choice.matched, choice.matched),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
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
        OutlinedTextField(
            state = comment,
            label = { Text(stringResource(R.string.alerts_comment)) },
            placeholder = { Text(defaultComment) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.alerts_sheet_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LabelChips(Labels(choice.labels))
        Button(
            onClick = { onSilence(end, comment.text.toString().ifBlank { defaultComment }) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.alerts_silence_until, shown))
        }
        choice.alerts.singleOrNull()?.let { alert ->
            TextButton(onClick = { onEdit(alert.fingerprint) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.alerts_edit))
            }
        }
    }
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        SilencePeriod.entries.forEach { option ->
            End(text = stringResource(option.title), isChosen = option == period, onChoose = { onPeriod(option) })
        }
        End(
            text =
                time?.let { stringResource(R.string.alerts_until_time, it) }
                    ?: stringResource(R.string.alerts_choose_time),
            isChosen = time != null,
            onChoose = { isPicking = true },
        )
    }
    if (isPicking) {
        EndTime(
            start = start,
            onChoose = { chosen ->
                isPicking = false
                onTime(chosen)
            },
            onCancel = { isPicking = false },
        )
    }
}

@Composable
private fun End(
    text: String,
    isChosen: Boolean,
    onChoose: () -> Unit,
) {
    ToggleButton(
        checked = isChosen,
        onCheckedChange = { onChoose() },
        modifier = Modifier.semantics { role = Role.RadioButton },
    ) {
        Text(text)
    }
}

@Composable
private fun EndTime(
    start: LocalTime,
    onChoose: (LocalTime) -> Unit,
    onCancel: () -> Unit,
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val picker = rememberTimePickerState(initialHour = start.hour, initialMinute = start.minute, is24Hour = is24Hour)
    TimePickerDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.alerts_choose_time)) },
        confirmButton = {
            TextButton(onClick = { onChoose(LocalTime.of(picker.hour, picker.minute)) }) {
                Text(stringResource(R.string.alerts_ok))
            }
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.alerts_cancel)) } },
    ) {
        TimePicker(picker)
    }
}
