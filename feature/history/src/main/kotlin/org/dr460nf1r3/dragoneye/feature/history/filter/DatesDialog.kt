package org.dr460nf1r3.dragoneye.feature.history.filter

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.dialog.DateRangeDialog
import org.dr460nf1r3.dragoneye.feature.history.R
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun DatesDialog(
    chosen: HistoryPeriod.Dates?,
    zone: ZoneId,
    onChoose: (HistoryPeriod.Dates) -> Unit,
    onDismiss: () -> Unit,
) {
    val days = chosen?.daysIn(zone)
    DateRangeDialog(
        title = stringResource(R.string.history_choose_dates),
        first = days?.start,
        last = days?.endInclusive,
        onChoose = { first, last ->
            onChoose(HistoryPeriod.Dates(daysFrom(first = first, last = last, zone = zone)))
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

internal fun HistoryPeriod.Dates.daysIn(zone: ZoneId): ClosedRange<LocalDate> =
    LocalDate.ofInstant(range.start, zone)..LocalDate.ofInstant(range.end, zone)
