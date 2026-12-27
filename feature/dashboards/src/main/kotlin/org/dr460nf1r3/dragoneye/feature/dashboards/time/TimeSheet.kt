package org.dr460nf1r3.dragoneye.feature.dashboards.time

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.ChoiceSheet
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** The [period] is the start for an absolute time. */
@Composable
internal fun TimeSheet(
    window: TimeWindow,
    period: TimeRange,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) {
        TimeChoice(window = window, period = period, zone = zone, onChoose = onChoose)
    }
}

@Composable
internal fun TimeChoice(
    window: TimeWindow,
    period: TimeRange,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isAbsolute by rememberSaveable { mutableStateOf(!window.isQuick) }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboards_time_title),
            style = MaterialTheme.typography.headlineSmallEmphasized,
            modifier = Modifier.semantics { heading() },
        )
        KindOfTime(isAbsolute, onChange = { isAbsolute = it })
        if (isAbsolute) {
            AbsoluteTime(period, zone, onChoose)
        } else {
            QuickGroup.entries.forEach { group ->
                QuickTimes(group = group, chosen = window, zone = zone, onChoose = onChoose)
            }
        }
    }
}

private val TimeWindow.isQuick: Boolean
    get() = this in LAST_WINDOWS || CalendarWindow.entries.any { it.window == this }

@Composable
private fun KindOfTime(
    isAbsolute: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier.fillMaxWidth(),
    ) {
        Kind(
            label = R.string.dashboards_quick,
            isChosen = !isAbsolute,
            onChoose = { onChange(false) },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            modifier = Modifier.weight(1f),
        )
        Kind(
            label = R.string.dashboards_absolute,
            isChosen = isAbsolute,
            onChoose = { onChange(true) },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Kind(
    @StringRes label: Int,
    isChosen: Boolean,
    onChoose: () -> Unit,
    shapes: ToggleButtonShapes,
    modifier: Modifier = Modifier,
) {
    ToggleButton(
        checked = isChosen,
        onCheckedChange = { onChoose() },
        shapes = shapes,
        modifier = modifier.semantics { role = Role.RadioButton },
    ) {
        Text(stringResource(label))
    }
}

private enum class QuickGroup(
    @get:StringRes val title: Int,
    val windows: List<TimeWindow>,
) {
    UNTIL_NOW(R.string.dashboards_until_now, LAST_WINDOWS),
    CALENDAR(R.string.dashboards_calendar, CalendarWindow.entries.filterNot { it.isFiscal }.map { it.window }),
    FISCAL(R.string.dashboards_fiscal, CalendarWindow.entries.filter { it.isFiscal }.map { it.window }),
}

@Composable
private fun QuickTimes(
    group: QuickGroup,
    chosen: TimeWindow,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        Text(
            text = stringResource(group.title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.windows.forEach { window ->
                FilterChip(
                    selected = window == chosen,
                    onClick = { onChoose(window) },
                    label = { Text(window.text(zone)) },
                    shape = CircleShape,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun TimeChoicePreview() {
    val now = Instant.EPOCH
    DragonEyeTheme(isMotionRemoved = false) {
        TimeChoice(
            window = LAST_WINDOWS.first(),
            period = TimeRange(start = now, end = now.plusSeconds(3600)),
            zone = ZoneOffset.UTC,
            onChoose = {},
        )
    }
}
