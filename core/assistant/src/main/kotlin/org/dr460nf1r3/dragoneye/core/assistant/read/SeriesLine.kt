package org.dr460nf1r3.dragoneye.core.assistant.read

import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.seriesText
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** One line of a chart. */
internal class SeriesLine(
    private val name: String,
    private val points: List<Point>,
) {
    private val Point.text: String
        get() = value?.let(::numberText) ?: "-"

    /** The key numbers come from all points, and the list has some of them if there are too many. */
    fun text(
        moments: Moments,
        zone: ZoneId,
    ): String {
        val values = points.mapNotNull { it.value }.filter(Double::isFinite)
        if (points.isEmpty() || values.isEmpty()) return "- ${shortLine(name)}: no values"
        val summary =
            "min=${numberText(values.min())} max=${numberText(values.max())} mean=${numberText(values.average())} " +
                "last=${points.last().text}"
        return "- ${shortLine(name)}: $summary\n  ${pointText(moments, zone)}"
    }

    private fun pointText(
        moments: Moments,
        zone: ZoneId,
    ): String {
        val shown = points.thinned()
        val step = shown.step()
        return if (step == null) {
            shown.joinToString("; ") { "${moments.text(it.time, zone)} ${it.text}" }
        } else {
            val start = moments.text(shown.first().time, zone)
            "from $start one value each ${step.seconds}s: " + shown.joinToString(" ") { it.text }
        }
    }

    data class Point(
        val time: Instant,
        val value: Double?,
    )
}

/** Each number column of a frame with a time column is a series. Empty for any other frame. */
internal fun Frame.series(): List<SeriesLine> {
    val times = fields.firstNotNullOfOrNull { it.column as? Column.Times } ?: return emptyList()
    return fields.mapNotNull { field ->
        (field.column as? Column.Numbers)?.let { SeriesLine(field.seriesName(this), pointsOf(times, it)) }
    }
}

private fun Field.seriesName(frame: Frame): String =
    displayName ?: frame.name ?: if (labels.isEmpty()) name else seriesText(labels)

private fun pointsOf(
    times: Column.Times,
    numbers: Column.Numbers,
): List<SeriesLine.Point> =
    times.epochMilliseconds.zip(numbers.values).mapNotNull { (time, value) ->
        time?.let { SeriesLine.Point(Instant.ofEpochMilli(it), value) }
    }

// Keeps the last point and others at equal distances before it.
private fun List<SeriesLine.Point>.thinned(): List<SeriesLine.Point> {
    val distance = (size + AssistantLimits.POINTS - 1) / AssistantLimits.POINTS
    return filterIndexed { index, _ -> (lastIndex - index) % distance == 0 }
}

// Null if the distances differ, for example after a gap.
private fun List<SeriesLine.Point>.step(): Duration? =
    zipWithNext { one, next -> Duration.between(one.time, next.time) }
        .distinct()
        .singleOrNull()
        ?.takeIf { it.seconds > 0 }
