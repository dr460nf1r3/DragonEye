package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.dr460nf1r3.dragoneye.core.chart.data.Bar
import org.dr460nf1r3.dragoneye.core.chart.draw.BarMark.Label
import org.dr460nf1r3.dragoneye.core.chart.draw.BarMark.State
import org.dr460nf1r3.dragoneye.core.chart.math.Extent
import org.dr460nf1r3.dragoneye.core.chart.math.ValueScale

private val LABEL_GAP = 4.dp

// The line of a text has space above and below its digits.
private const val DIGITS_SHARE = 0.8f

/** The size of the mark of a state next to a text. */
internal const val STATE_SHARE = 0.6f

/** The space of one category. Its values go up, or to the right if [isHorizontal]. */
internal class BarFrame(
    private val area: Rect,
    private val isHorizontal: Boolean,
) {
    /** The [bars] with their labels, if [hasLabels]. The [scales] are the ones of the axes. */
    fun marks(
        bars: List<Bar>,
        scales: List<ValueScale>,
        text: PlotText,
        hasLabels: Boolean,
        isStacked: Boolean,
    ): List<BarMark> =
        bars.map { bar ->
            val place = areaOf(bar, scales[bar.series.axis])
            val label = if (hasLabels) labelOf(bar = bar, place = place, text = text, isStacked = isStacked) else null
            val state = stateOf(bar = bar, place = place, label = label, text = text, isStacked = isStacked)
            BarMark(bar = bar, area = place, label = label, state = state)
        }

    private fun areaOf(
        bar: Bar,
        scale: ValueScale,
    ): Rect {
        val low = scale.shareOf(minOf(a = bar.extent.base, b = bar.extent.top))
        val high = scale.shareOf(maxOf(a = bar.extent.base, b = bar.extent.top))
        val start = bar.slot.start.toFloat()
        val end = start + bar.slot.size.toFloat()
        return if (isHorizontal) {
            Rect(
                left = area.left + low * area.width,
                top = area.top + start * area.height,
                right = area.left + high * area.width,
                bottom = area.top + end * area.height,
            )
        } else {
            Rect(
                left = area.left + start * area.width,
                top = area.bottom - high * area.height,
                right = area.left + end * area.width,
                bottom = area.bottom - low * area.height,
            )
        }
    }

    // A part of a stack has another part after it, so its label is in its middle.
    private fun labelOf(
        bar: Bar,
        place: Rect,
        text: PlotText,
        isStacked: Boolean,
    ): Label? {
        if (place.isTooThin(text)) return null
        val label = text.measure(bar.text)
        val size = label.size.toSize()
        val gap = text.pixels(LABEL_GAP)
        val inside = if (isStacked) place.center else endOf(extent = bar.extent, place = place, size = size, gap = -gap)
        val outside = endOf(extent = bar.extent, place = place, size = size, gap = gap)
        return when {
            !label.isNarrowerThan(place) -> null
            !isStacked && area.holds(outside, size) -> label.around(outside, isInside = false)
            place.holds(inside, size, gap = if (isStacked) gap / 2 else 0f) -> label.around(inside, isInside = true)
            else -> null
        }
    }

    // The marks of all bars are next to zero, where the eye finds them in one line.
    private fun stateOf(
        bar: Bar,
        place: Rect,
        label: Label?,
        text: PlotText,
        isStacked: Boolean,
    ): State? {
        val severity = bar.color.severity
        val diameter = text.lineHeight * STATE_SHARE
        if (severity == null || diameter > place.thickness()) return null
        val size = Size(width = diameter, height = diameter)
        val gap = text.pixels(LABEL_GAP)
        val end = Extent(base = bar.extent.top, top = bar.extent.base)
        val inside = endOf(extent = end, place = place, size = size, gap = -gap)
        val behind = if (label == null || label.isInside) gap else gap + label.area.length() + gap
        val outside = endOf(extent = bar.extent, place = place, size = size, gap = behind)
        val isFree = label == null || !label.area.inflate(diameter / 2).contains(inside)
        return when {
            isFree && place.holds(inside, size, gap = gap / 2) -> {
                State(severity = severity, center = inside, diameter = diameter, isInside = true)
            }

            !isStacked && area.holds(outside, size) -> {
                State(severity = severity, center = outside, diameter = diameter, isInside = false)
            }

            else -> {
                null
            }
        }
    }

    private fun Rect.thickness() = if (isHorizontal) height else width

    private fun Rect.length() = if (isHorizontal) width else height

    // A measurement is slow, and a chart can have a thousand bars that are thinner than one digit.
    private fun Rect.isTooThin(text: PlotText) =
        if (isHorizontal) height < text.lineHeight * DIGITS_SHARE else width < text.digitWidth

    private fun TextLayoutResult.isNarrowerThan(place: Rect) =
        if (isHorizontal) size.height * DIGITS_SHARE <= place.height else size.width <= place.width

    // The middle of a label that is the gap after the end of the bar, or before it for a negative one.
    private fun endOf(
        extent: Extent,
        place: Rect,
        size: Size,
        gap: Float,
    ): Offset {
        val isBelow = extent.top < extent.base
        return if (isHorizontal) {
            val distance = gap + if (gap > 0) size.width / 2 else -size.width / 2
            Offset(x = if (isBelow) place.left - distance else place.right + distance, y = place.center.y)
        } else {
            val distance = gap + if (gap > 0) size.height / 2 else -size.height / 2
            Offset(x = place.center.x, y = if (isBelow) place.bottom + distance else place.top - distance)
        }
    }

    // Only the direction of the values counts, because the digits are lower than their line.
    private fun Rect.holds(
        center: Offset,
        label: Size,
        gap: Float = 0f,
    ): Boolean =
        if (isHorizontal) {
            center.x - label.width / 2 - gap >= left && center.x + label.width / 2 + gap <= right
        } else {
            center.y - label.height / 2 - gap >= top && center.y + label.height / 2 + gap <= bottom
        }
}

internal fun TextLayoutResult.around(
    center: Offset,
    isInside: Boolean,
) = Label(text = this, place = center - Offset(x = size.width / 2f, y = size.height / 2f), isInside = isInside)

// Zero has no place on a logarithmic axis, so a bar starts at the lowest value there.
internal fun ValueScale.shareOf(value: Double): Float =
    fraction(value).let { if (it.isNaN()) 0.0 else it.coerceIn(minimumValue = 0.0, maximumValue = 1.0) }.toFloat()
