package org.dr460nf1r3.dragoneye.feature.alerts.component

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Formatter
import java.util.Locale

/** Writes the times of a screen in the language and the clock format of the phone. */
@Immutable
internal data class ShownTime(
    val now: Instant,
    val zone: ZoneId,
)

/** For example "2:30 PM", with the date if it is not today. */
@Composable
@ReadOnlyComposable
internal fun ShownTime.moment(moment: Instant): String {
    val isToday = moment.atZone(zone).toLocalDate() == now.atZone(zone).toLocalDate()
    val date = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL
    val flags = DateUtils.FORMAT_SHOW_TIME or if (isToday) 0 else date
    val millis = moment.toEpochMilli()
    val context = LocalContext.current
    return Formatter(StringBuilder(), locale()).use { formatter ->
        DateUtils.formatDateRange(context, formatter, millis, millis, flags, zone.id).toString()
    }
}

/** For example "12 minutes ago". */
internal fun ShownTime.age(moment: Instant): String =
    DateUtils
        .getRelativeTimeSpanString(moment.toEpochMilli(), now.toEpochMilli(), DateUtils.MINUTE_IN_MILLIS)
        .toString()

/** For example "2 hr, 5 min". Two units are exact enough for the length of an alert. */
@Composable
@ReadOnlyComposable
internal fun Duration.text(): String {
    val days = Measure(toDays(), MeasureUnit.DAY)
    val hours = Measure(toHoursPart(), MeasureUnit.HOUR)
    val minutes = Measure(toMinutesPart(), MeasureUnit.MINUTE)
    val seconds = Measure(toSecondsPart(), MeasureUnit.SECOND)
    val (first, second) =
        listOf(days to hours, hours to minutes, minutes to seconds)
            .firstOrNull { (large, _) -> !large.isZero }
            ?: Pair(seconds, null)
    val format = MeasureFormat.getInstance(locale(), MeasureFormat.FormatWidth.SHORT)
    return if (second == null || second.isZero) format.format(first) else format.formatMeasures(first, second)
}

private val Measure.isZero: Boolean
    get() = number.toLong() == 0L

@Composable
@ReadOnlyComposable
private fun locale(): Locale = LocalConfiguration.current.locales[0]
