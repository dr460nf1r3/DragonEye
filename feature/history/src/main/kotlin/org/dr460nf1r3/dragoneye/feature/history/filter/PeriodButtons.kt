package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ButtonGroupDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** A connected group that wraps, because a menu for the last buttons would hide the chosen one with a large font. */
@Composable
internal fun PeriodButtons(
    period: HistoryPeriod,
    zone: ZoneId,
    onShow: (HistoryPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isChoosingDates by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            LastPeriod.entries.forEachIndexed { index, last ->
                PeriodButton(
                    label = last.label,
                    isChosen = period == HistoryPeriod.Last(last),
                    onChoose = { onShow(HistoryPeriod.Last(last)) },
                    shapes =
                        if (index == 0) {
                            ButtonGroupDefaults.connectedLeadingButtonShapes()
                        } else {
                            ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                )
            }
            PeriodButton(
                label = R.string.history_dates,
                isChosen = period is HistoryPeriod.Dates,
                onChoose = { isChoosingDates = true },
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            )
        }
        if (period is HistoryPeriod.Dates) {
            Text(
                text = period.text(zone),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (isChoosingDates) {
        DatesDialog(
            chosen = period as? HistoryPeriod.Dates,
            zone = zone,
            onChoose = onShow,
            onDismiss = { isChoosingDates = false },
        )
    }
}

@Composable
private fun PeriodButton(
    @StringRes label: Int,
    isChosen: Boolean,
    onChoose: () -> Unit,
    shapes: ToggleButtonShapes,
) {
    ToggleButton(
        checked = isChosen,
        onCheckedChange = { onChoose() },
        shapes = shapes,
        modifier = Modifier.semantics { role = Role.RadioButton },
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun HistoryPeriod.Dates.text(zone: ZoneId): String {
    val format =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalConfiguration.current.locales[0])
    val date = { time: Instant -> format.format(time.atZone(zone)) }
    return stringResource(R.string.history_from_to, date(range.start), date(range.end))
}

@PreviewLightDark
@Composable
private fun PeriodButtonsPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        PeriodButtons(period = HistoryPeriod.Last(LastPeriod.WEEK), zone = ZoneOffset.UTC, onShow = {})
    }
}
