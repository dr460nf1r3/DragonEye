package org.dr460nf1r3.dragoneye.feature.query.target.listing

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

private val SHORT = 10.milliseconds

/** Writes the times of a list that Prometheus gave at the time [loadedAt]. */
@Immutable
internal data class ListTime(
    val loadedAt: Instant,
    val zone: ZoneId,
)

/** For example "12 seconds ago". The clock of the server can be ahead, but nothing happens in the future. */
internal fun ListTime.ago(moment: Instant): String {
    val now = loadedAt.toEpochMilli()
    val then = moment.toEpochMilli().coerceAtMost(now)
    return DateUtils.getRelativeTimeSpanString(then, now, DateUtils.SECOND_IN_MILLIS).toString()
}

@Composable
@ReadOnlyComposable
internal fun ListTime.date(moment: Instant): String {
    val format = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    return moment.atZone(zone).format(format.withLocale(LocalConfiguration.current.locales[0]))
}

/** The notation of Prometheus, for example "5.4ms" or "1h 30m". The shorter a time is, the more digits it needs. */
internal fun Duration.text(): String =
    when {
        this == Duration.ZERO -> toString()
        this < 1.milliseconds -> toString(DurationUnit.MILLISECONDS, decimals = 2)
        this < SHORT -> toString(DurationUnit.MILLISECONDS, decimals = 1)
        else -> inWholeMilliseconds.milliseconds.toString()
    }
