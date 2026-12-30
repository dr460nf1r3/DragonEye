package org.dr460nf1r3.dragoneye.feature.health.report

import android.content.Context
import android.text.format.Formatter
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import org.dr460nf1r3.dragoneye.core.ui.time.AgePosition
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant

/** Writes values in the language of the phone. The [now] is the time at which the app read them. */
internal class HealthText(
    private val context: Context,
    private val times: TimeText,
    private val now: Instant,
) {
    fun string(
        @StringRes text: Int,
        vararg values: String,
    ): String = context.getString(text, *values)

    fun count(
        @PluralsRes text: Int,
        count: Int,
    ): String = context.resources.getQuantityString(text, count, count)

    fun number(number: Number): String =
        NumberFormat.getIntegerInstance(context.resources.configuration.locales[0]).format(number)

    fun size(bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

    /** For a sentence that does not start with it. */
    fun age(time: Instant): String = times.age(time, now, AgePosition.INSIDE)

    fun uptime(startedAt: Instant): String = times.duration(Duration.between(startedAt, now))
}
