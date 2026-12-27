package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.ui.layout.ConnectedChoice
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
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
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap), modifier = modifier) {
        ConnectedChoice(
            options = LastPeriod.entries + null,
            chosen = (period as? HistoryPeriod.Last)?.period,
            onChoose = { last -> if (last == null) isChoosingDates = true else onShow(HistoryPeriod.Last(last)) },
        ) { last ->
            stringResource(last?.label ?: R.string.history_dates)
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
