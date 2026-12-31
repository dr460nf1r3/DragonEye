package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

// A shorter part of a name says nothing.
private const val SHORTEST_NAME = 4
private const val ELLIPSIS = "\u2026"

/**
 * All values in a smaller step are better than some of them in a larger one. Nobody knows what several values without
 * their names are, so then the widget shows fewer values and says how many are left.
 */
internal fun WidgetRoom.linesFor(
    values: List<StatValue>,
    arrangement: Arrangement,
    text: SurfaceText,
): List<StatLine> =
    setOf(arrangement.step, WidgetText.SMALL, WidgetText.LABEL)
        .asSequence()
        .filter { it >= arrangement.step }
        .flatMap { choicesOf(values = values, height = arrangement.height, step = it, text = text) }
        .filter { isToldApart(it) }
        .maxWith(
            compareBy(
                { lines -> lines.all { ruler.lineWidth(it.value.shown(), it.step) <= width } },
                { lines -> lines.size == values.size || lines.last().more != null },
                { lines -> lines.size == values.size },
                { lines -> lines.all { it.value.label == null || it.hasNameBehind } },
                { lines -> lines.all { it.value.label == null || it.name != null } },
            ),
        )

private fun WidgetRoom.choicesOf(
    values: List<StatValue>,
    height: Dp,
    step: WidgetText,
    text: SurfaceText,
): List<List<StatLine>> {
    val pair = ruler.lineHeight(step) + ruler.lineHeight(WidgetText.LABEL)
    val besides = lines(step, height).coerceAtMost(values.size)
    val above = (height / pair).toInt().coerceAtMost(values.size)
    val lines = (besides downTo 1).map { linesFor(values = values, count = it, step = step, text = text) }
    return lines + lines.filter { it.size <= above }.map { choice -> choice.map { withNameAbove(it) } }
}

internal fun WidgetRoom.linesFor(
    values: List<StatValue>,
    count: Int,
    step: WidgetText,
    text: SurfaceText,
): List<StatLine> {
    val hidden = values.size - count
    return values.take(count).mapIndexed { index, value ->
        lineFor(value, step, more = text.hidden(hidden).takeIf { hidden > 0 && index == count - 1 })
    }
}

// The number of the hidden values has no other place, so the name leaves before it.
private fun WidgetRoom.lineFor(
    value: StatValue,
    step: WidgetText,
    more: String?,
): StatLine {
    val space = asideWidth(value, step, more = null)
    return StatLine(
        value = value,
        step = step,
        name = value.label?.takeIf { isReadable(it, asideWidth(value, step, more)) },
        isNameAbove = false,
        more = more?.takeIf { ruler.width(it, WidgetText.LABEL) <= space },
    )
}

private fun WidgetRoom.withNameAbove(line: StatLine): StatLine =
    line.copy(name = line.value.label?.takeIf { isReadable(it, width) }, isNameAbove = true)

private fun WidgetRoom.asideWidth(
    value: StatValue,
    step: WidgetText,
    more: String?,
): Dp {
    val gap = WidgetScale.spacing.iconGap
    val end = if (more == null) 0.dp else ruler.width(more, WidgetText.LABEL) + gap
    return width - ruler.lineWidth(value.shown(), step) - gap - end
}

private fun WidgetRoom.isReadable(
    name: String,
    space: Dp,
): Boolean {
    val shortest = if (name.length > SHORTEST_NAME) name.take(SHORTEST_NAME) + ELLIPSIS else name
    return ruler.width(shortest, WidgetText.LABEL) <= space
}

private fun WidgetRoom.isToldApart(lines: List<StatLine>): Boolean =
    areToldApart(
        lines.map { line ->
            val space = if (line.isNameAbove) width else asideWidth(line.value, line.step, line.more)
            line.value.label.orEmpty() to line.name?.let { ruler.visible(it, WidgetText.LABEL, space) }.orEmpty()
        },
    )

/**
 * Whether the visible part of each name can only mean this name. Two names can have the same start, and then a part of
 * one of them can also mean the other one.
 */
internal fun areToldApart(names: List<Pair<String, String>>): Boolean {
    val all = names.map { (name, _) -> name }.distinct()
    return names.size == 1 ||
        names.all { (name, visible) ->
            visible == name || all.count { it.startsWith(visible.removeSuffix(ELLIPSIS)) } == 1
        }
}

// A value without a text already shows its name.
private val StatValue.label: String?
    get() = name.takeIf { text != null }
