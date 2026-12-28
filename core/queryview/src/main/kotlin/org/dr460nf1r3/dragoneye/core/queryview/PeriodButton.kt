package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.core.chart.time.TimeButton
import org.dr460nf1r3.dragoneye.core.chart.time.TimeSheet
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.ZoneId

/** Shows the [window] and opens the sheet that changes it. The [period] is the window at the current time. */
@Composable
public fun PeriodButton(
    window: TimeWindow,
    period: TimeRange,
    zone: ZoneId,
    onChoose: (TimeWindow) -> Unit,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    TimeButton(
        window = window,
        zone = zone,
        onClick = { isOpen = true },
        colors = ButtonDefaults.filledTonalButtonColors(),
    )
    if (isOpen) {
        TimeSheet(
            window = window,
            period = period,
            zone = zone,
            onChoose = { chosen ->
                isOpen = false
                onChoose(chosen)
            },
            onDismiss = { isOpen = false },
        )
    }
}
