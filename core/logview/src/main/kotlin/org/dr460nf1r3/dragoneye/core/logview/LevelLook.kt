package org.dr460nf1r3.dragoneye.core.logview

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import java.time.temporal.ChronoUnit
import org.dr460nf1r3.dragoneye.core.look.R as Common

/** Six levels share four colours, so a colour never stands without the [title]. */
internal val LogLevel.look: Severity
    get() =
        when (this) {
            LogLevel.CRITICAL, LogLevel.ERROR -> Severity.CRITICAL
            LogLevel.WARNING -> Severity.WARNING
            LogLevel.INFO -> Severity.INFO
            LogLevel.DEBUG, LogLevel.TRACE -> Severity.NEUTRAL
        }

@get:StringRes
internal val LogLevel.title: Int
    get() =
        when (this) {
            LogLevel.CRITICAL -> Common.string.look_critical
            LogLevel.ERROR -> R.string.logview_error
            LogLevel.WARNING -> Common.string.look_warning
            LogLevel.INFO -> Common.string.look_info
            LogLevel.DEBUG -> R.string.logview_debug
            LogLevel.TRACE -> R.string.logview_trace
        }

/** The time and the level of a line, for example "2:30:05.123 PM · Error". Empty without both. */
@Composable
@ReadOnlyComposable
internal fun lineHeading(
    line: LogLine,
    time: ShownTime?,
    level: LogLevel?,
): String =
    listOfNotNull(time?.moment(line.time, ChronoUnit.MILLIS), level?.let { stringResource(it.title) })
        .joinToString(" · ")
