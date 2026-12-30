package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.button.BarTextButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import java.time.ZoneId

/** Shows the time range and opens the [TimeSheet]. */
@Composable
public fun TimeButton(
    window: TimeWindow,
    zone: ZoneId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val time = window.text(zone)
    SecondButton(text = time, onClick = onClick, modifier = modifier.describedAs(time), icon = R.drawable.chart_time)
}

/** The [TimeButton] on a floating toolbar. A [disabledReason] turns it off, and TalkBack reads the reason. */
@Composable
public fun TimeBarButton(
    window: TimeWindow,
    zone: ZoneId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    disabledReason: String? = null,
) {
    val time = window.text(zone)
    BarTextButton(
        text = time,
        onClick = onClick,
        modifier = modifier.describedAs(time, disabledReason),
        isEnabled = disabledReason == null,
        icon = R.drawable.chart_time,
    )
}

@Composable
private fun Modifier.describedAs(
    time: String,
    disabledReason: String? = null,
): Modifier {
    val description = stringResource(R.string.chart_time, time)
    return semantics {
        contentDescription = description
        disabledReason?.let { stateDescription = it }
    }
}
