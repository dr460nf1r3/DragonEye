package org.dr460nf1r3.dragoneye.core.ui.time

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import org.dr460nf1r3.dragoneye.core.ui.R
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.temporal.ChronoUnit
import java.util.Locale

// A line that is too long must not break between "3" and "ms".
private const val NO_BREAK = '\u00a0'
private val WHOLE_SECONDS = Duration.ofSeconds(10)
private const val NANO_DIGITS = 9
private const val MILLI_DIGITS = 3

/** The words of [TimeText.duration]. */
internal class DurationText(
    private val resources: Resources,
) {
    private val locale: Locale get() = resources.configuration.locales[0]

    fun text(
        length: Duration,
        smallest: ChronoUnit,
    ): String {
        val known = length.coerceAtLeast(Duration.ZERO)
        return if (smallest == ChronoUnit.MILLIS && known < WHOLE_SECONDS) measured(known) else rounded(known, smallest)
    }

    private fun measured(length: Duration): String {
        val seconds = BigDecimal.valueOf(length.toNanos(), NANO_DIGITS)
        val milliseconds = seconds.movePointRight(MILLI_DIGITS)
        val measure =
            when {
                seconds >= BigDecimal.ONE -> Measure(seconds.cut(digits = 1), MeasureUnit.SECOND)
                milliseconds >= BigDecimal.TEN -> Measure(milliseconds.cut(digits = 0), MeasureUnit.MILLISECOND)
                milliseconds >= BigDecimal.ONE -> Measure(milliseconds.cut(digits = 1), MeasureUnit.MILLISECOND)
                else -> Measure(milliseconds.cut(digits = 2), MeasureUnit.MILLISECOND)
            }
        return MeasureFormat
            .getInstance(locale, MeasureFormat.FormatWidth.SHORT)
            .format(measure)
            .replace(oldChar = ' ', newChar = NO_BREAK)
    }

    private fun BigDecimal.cut(digits: Int): BigDecimal = setScale(digits, RoundingMode.DOWN)

    private fun rounded(
        known: Duration,
        smallest: ChronoUnit,
    ): String {
        val amounts =
            listOf(
                Measure(known.toDays(), MeasureUnit.DAY),
                Measure(known.toHoursPart(), MeasureUnit.HOUR),
                Measure(known.toMinutesPart(), MeasureUnit.MINUTE),
                Measure(known.toSecondsPart(), MeasureUnit.SECOND),
            )
        val shown = if (smallest == ChronoUnit.MINUTES) amounts.dropLast(1) else amounts
        val parts =
            shown
                .asSequence()
                .dropWhile(::isZero)
                .take(2)
                .filterNot(::isZero)
                .toList()
        val format = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.SHORT)
        return when {
            parts.size == 2 -> format.formatMeasures(parts.first(), parts.last())
            parts.size == 1 -> format.format(parts.single())
            smallest == ChronoUnit.SECONDS -> format.format(amounts.last())
            else -> resources.getString(R.string.ui_less_than_minute)
        }
    }

    private fun isZero(measure: Measure) = measure.number.toLong() == 0L
}
