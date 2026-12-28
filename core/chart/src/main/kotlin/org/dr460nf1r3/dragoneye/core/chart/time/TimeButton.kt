package org.dr460nf1r3.dragoneye.core.chart.time

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import java.time.ZoneId

/** Shows the time range and opens the [TimeSheet]. */
@Composable
public fun TimeButton(
    window: TimeWindow,
    zone: ZoneId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
) {
    val time = window.text(zone)
    val description = stringResource(R.string.chart_time, time)
    TextButton(
        onClick = onClick,
        enabled = isEnabled,
        colors = colors,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Icon(painterResource(R.drawable.chart_time), contentDescription = null)
        Spacer(Modifier.width(MaterialTheme.spacing.iconGap))
        Text(
            text = time,
            style = MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
