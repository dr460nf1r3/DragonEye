package org.dr460nf1r3.dragoneye.feature.notifications.rules

import android.text.format.DateFormat
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
import org.dr460nf1r3.dragoneye.core.ui.layout.Section
import org.dr460nf1r3.dragoneye.feature.notifications.R
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val ROWS = 4
private val NIGHT = QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))

/** The start, the end and the days are only there while the quiet hours are on. */
@Composable
internal fun QuietHoursSection(
    hours: QuietHours?,
    onChange: ((QuietHours?) -> QuietHours?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Section(stringResource(R.string.notifications_quiet_hours), modifier, itemGap = ListItemDefaults.SegmentedGap) {
        SwitchRow(
            name = stringResource(R.string.notifications_quiet_hours_use),
            hint = stringResource(R.string.notifications_quiet_hours_hint),
            isOn = hours != null,
            onChange = { isOn -> onChange { if (isOn) NIGHT else null } },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = if (hours == null) 1 else ROWS),
        )
        if (hours != null) {
            TimeRow(
                name = stringResource(R.string.notifications_start),
                hint = null,
                time = hours.start,
                onChoose = { time -> onChange { it?.copy(start = time) } },
                index = 1,
            )
            TimeRow(
                name = stringResource(R.string.notifications_end),
                hint = stringResource(R.string.notifications_next_day).takeIf { hours.end <= hours.start },
                time = hours.end,
                onChoose = { time -> onChange { it?.copy(end = time) } },
                index = 2,
            )
            DaysRow(
                hours = hours,
                onToggle = { day -> onChange { it?.toggle(day) } },
                shape = ListItemDefaults.segmentedShapes(index = ROWS - 1, count = ROWS).shape,
            )
        }
    }
}

private fun QuietHours.toggle(day: DayOfWeek): QuietHours = copy(days = if (day in days) days - day else days + day)

@Composable
private fun TimeRow(
    name: String,
    hint: String?,
    time: LocalTime,
    onChoose: (LocalTime) -> Unit,
    index: Int,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    SegmentedListItem(
        onClick = { isChoosing = true },
        shapes = ListItemDefaults.segmentedShapes(index, ROWS),
        colors = rowColors(),
        supportingContent = hint?.let { { Text(it) } },
        trailingContent = { Text(time.text(), style = MaterialTheme.typography.bodyLarge) },
    ) { Text(name) }
    if (isChoosing) {
        TimeDialog(
            title = name,
            time = time,
            onChoose = { chosen ->
                isChoosing = false
                onChoose(chosen)
            },
            onDismiss = { isChoosing = false },
        )
    }
}

// The time picker also follows the 24-hour setting of the phone.
@Composable
private fun LocalTime.text(): String {
    val locale = LocalConfiguration.current.locales[0]
    val fields = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    return format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, fields), locale))
}
