package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

// A shorter part of a name says nothing.
private const val SHORTEST_NAME = 4

/** All values in a smaller step are better than some of them in a larger one. */
internal fun WidgetRoom.linesFor(
    values: List<StatValue>,
    arrangement: Arrangement,
    text: SurfaceText,
): List<StatLine> =
    setOf(arrangement.step, WidgetText.SMALL, WidgetText.LABEL)
        .filter { it >= arrangement.step }
        .map { step -> linesFor(values = values, step = step, count = lines(step, arrangement.height), text = text) }
        .maxWith(
            compareBy(
                { lines -> lines.all { ruler.lineWidth(it.value.shown(), it.step) <= width } },
                { lines -> lines.size == values.size },
                { lines -> lines.all { it.hidden == 0 || it.more != null } },
                { lines -> lines.all { it.value.text == null || it.value.name == null || it.name != null } },
            ),
        )

private fun WidgetRoom.linesFor(
    values: List<StatValue>,
    step: WidgetText,
    count: Int,
    text: SurfaceText,
): List<StatLine> {
    val shown = values.take(count)
    val hidden = values.size - shown.size
    return shown.mapIndexed { index, value ->
        lineFor(value = value, step = step, hidden = if (index == shown.lastIndex) hidden else 0, text = text)
    }
}

// The number of the hidden values has no other place, so the name leaves before it.
private fun WidgetRoom.lineFor(
    value: StatValue,
    step: WidgetText,
    hidden: Int,
    text: SurfaceText,
): StatLine {
    val gap = WidgetScale.spacing.iconGap
    val space = width - ruler.lineWidth(value.shown(), step) - gap
    val more = text.hidden(hidden).takeIf { hidden > 0 && ruler.width(it, WidgetText.LABEL) <= space }
    val spaceForMore = if (more == null) 0.dp else ruler.width(more, WidgetText.LABEL) + gap
    val name = value.name.takeIf { value.text != null }
    val shortest = name?.let { if (it.length > SHORTEST_NAME) it.take(SHORTEST_NAME) + "\u2026" else it }.orEmpty()
    return StatLine(
        value = value,
        step = step,
        name = name?.takeIf { ruler.width(shortest, WidgetText.LABEL) <= space - spaceForMore },
        more = more,
        hidden = hidden,
    )
}
