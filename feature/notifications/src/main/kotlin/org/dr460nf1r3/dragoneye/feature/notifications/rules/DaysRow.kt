package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.feature.notifications.R
import org.dr460nf1r3.dragoneye.feature.notifications.component.BUTTON_HEIGHT
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.WeekFields

// Seven do not fit into one line, and four leave no day alone on the second one.
private const val DAYS_IN_LINE = 4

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
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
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
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = DAYS_IN_LINE,
    ) {
        DayOfWeek.entries.indices.map { first + it.toLong() }.forEach { day ->
            val name = day.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            ToggleButton(
                checked = day in hours.days,
                onCheckedChange = { onToggle(day) },
                modifier = Modifier.heightIn(min = BUTTON_HEIGHT).semantics { contentDescription = name },
                colors = colors,
            ) { Text(day.getDisplayName(TextStyle.SHORT_STANDALONE, locale)) }
        }
    }
}
