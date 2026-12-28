package org.dr460nf1r3.dragoneye.wear.app.look

import android.content.Context
import android.content.res.Resources
import android.text.format.DateUtils
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val DAY = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR

/** The texts of a screen in the language and the time format of the watch. */
internal class WatchTexts(
    private val context: Context,
    private val resources: Resources,
) {
    fun textOf(
        @StringRes text: Int,
        vararg values: Any,
    ): String = resources.getString(text, *values)

    fun countOf(
        @PluralsRes text: Int,
        count: Int,
    ): String = resources.getQuantityString(text, count, count)

    /** Short, for example "2 hr. ago". */
    fun ageOf(
        time: Instant,
        now: Instant,
    ): String {
        val age =
            DateUtils.getRelativeTimeSpanString(
                minOf(a = time, b = now).toEpochMilli(),
                now.toEpochMilli(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            )
        return age.toString()
    }

    /** The time, and the day if it is not the one of [now]. */
    fun timeOf(
        time: Instant,
        now: Instant,
    ): String {
        val zone = ZoneId.systemDefault()
        val isToday = LocalDate.ofInstant(time, zone) == LocalDate.ofInstant(now, zone)
        val day = if (isToday) 0 else DAY
        return DateUtils.formatDateTime(context, time.toEpochMilli(), DateUtils.FORMAT_SHOW_TIME or day)
    }
}

@Composable
internal fun rememberWatchTexts(): WatchTexts {
    val context = LocalContext.current
    val resources = LocalResources.current
    return remember(context, resources) { WatchTexts(context, resources) }
}
