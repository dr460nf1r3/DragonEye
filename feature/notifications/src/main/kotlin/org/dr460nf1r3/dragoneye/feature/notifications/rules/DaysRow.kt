package org.dr460nf1r3.dragoneye.feature.notifications.rules

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.ui.layout.MultiChoice
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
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
    ButtonsRow(name = stringResource(R.string.notifications_days), shape = shape, modifier = modifier) {
        DayButtons(hours, onToggle)
        if (hours.days.isEmpty()) ProblemText(R.string.notifications_no_day)
    }
}

@Composable
private fun DayButtons(
    hours: QuietHours,
    onToggle: (DayOfWeek) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val first = WeekFields.of(locale).firstDayOfWeek
    MultiChoice(
        options = DayOfWeek.entries.indices.map { first + it.toLong() },
        isChosen = hours.days::contains,
        onToggle = onToggle,
        description = { it.getDisplayName(TextStyle.FULL_STANDALONE, locale) },
    ) { it.getDisplayName(TextStyle.SHORT_STANDALONE, locale) }
}
