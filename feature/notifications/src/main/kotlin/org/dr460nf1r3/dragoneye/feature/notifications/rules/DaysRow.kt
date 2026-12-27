package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.ui.layout.CardColumn
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.notifications.R
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields

/** The week starts with the first day of the country of the user. */
@Composable
internal fun DaysRow(
    hours: QuietHours,
    onToggle: (DayOfWeek) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
    ) {
        CardColumn(gap = MaterialTheme.spacing.itemGap) {
            Text(stringResource(R.string.notifications_days), style = MaterialTheme.typography.bodyLarge)
            DayButtons(hours, onToggle)
            if (hours.days.isEmpty()) {
                Text(
                    text = stringResource(R.string.notifications_no_day),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun DayButtons(
    hours: QuietHours,
    onToggle: (DayOfWeek) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val first = WeekFields.of(locale).firstDayOfWeek
    val colors =
        ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    ChipRow {
        DayOfWeek.entries.indices.map { first + it.toLong() }.forEach { day ->
            val name = day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            ToggleButton(
                checked = day in hours.days,
                onCheckedChange = { onToggle(day) },
                modifier = Modifier.semantics { contentDescription = name },
                colors = colors,
            ) { Text(day.getDisplayName(TextStyle.SHORT_STANDALONE, locale)) }
        }
    }
}
