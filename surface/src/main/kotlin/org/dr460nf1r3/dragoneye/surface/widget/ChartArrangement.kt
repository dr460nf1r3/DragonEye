package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

// A lower chart is not readable, and a lower one with axes has more labels than lines.
private val LOWEST_CHART = 24.dp
private val LOWEST_AXES = 72.dp
private val LOWEST_LARGE = 130.dp
private val SHORTEST_TITLE = 48.dp

// Glance has at most ten parts next to or below each other.
private const val MOST_CELLS = 5

/** What a chart widget shows. The [chart] is its height, or null if a large font leaves no space for it. */
internal data class ChartArrangement(
    val head: ChartHead,
    val values: ChartValues,
    val chart: Dp?,
) {
    val hasAxes: Boolean get() = values is ChartValues.Grid && chart != null && chart >= LOWEST_AXES
}

/** The value is the last part that leaves. Before it, the first line leaves, and before that the chart. */
internal fun WidgetRoom.arrangeChart(
    title: String,
    values: List<StatValue>,
    content: SurfaceContent<*>,
    text: SurfaceText,
): ChartArrangement {
    val isLarge = height >= LOWEST_LARGE
    val head = headOf(title = title, content = content, text = text, isLarge = isLarge)
    val single = ChartValues.Single(singleOf(values, text))
    val grid = if (isLarge) gridOf(values, height - heightOf(head) - LOWEST_AXES) else null
    val whole = listOfNotNull(grid, single).map { ChartArrangement(head, it, chartHeight(head, it)) }
    return whole.firstOrNull { it.chart != null }
        ?: ChartArrangement(
            head = head.takeIf { heightOf(it) + heightOf(single) <= height } ?: ChartHead(),
            values = single,
            chart = null,
        )
}

private fun WidgetRoom.chartHeight(
    head: ChartHead,
    values: ChartValues,
): Dp? {
    val left = height - heightOf(head) - heightOf(values) - WidgetScale.spacing.lineGap
    return left.takeIf { it >= LOWEST_CHART }
}

// The title comes from the user and can have any length, so it loses its space before the time.
private fun WidgetRoom.headOf(
    title: String,
    content: SurfaceContent<*>,
    text: SurfaceText,
    isLarge: Boolean,
): ChartHead {
    val old = content as? SurfaceContent.Stale
    val ages = listOfNotNull(text.age(content), old?.let(text::shortAge))
    val clock = if (old == null) 0.dp else WidgetScale.smallMarkSize + WidgetScale.spacing.lineGap
    val widthOf = { age: String -> clock + ruler.width(age, WidgetText.LABEL) }
    val spaceNextTo = { age: String -> width - widthOf(age) - WidgetScale.spacing.iconGap }
    val whole = ages.find { ruler.width(title, WidgetText.TITLE) <= spaceNextTo(it) }
    val below = ages.find { widthOf(it) <= width }.takeIf { isLarge }
    val shortest = ages.lastOrNull()
    return when {
        whole != null -> ChartHead(title, whole)
        below != null -> ChartHead(title, below, isAgeBelow = true)
        shortest != null && spaceNextTo(shortest) >= SHORTEST_TITLE -> ChartHead(title, shortest)
        shortest != null && widthOf(shortest) <= width -> ChartHead(age = shortest)
        else -> ChartHead(title)
    }
}

private fun WidgetRoom.heightOf(head: ChartHead): Dp {
    val title = if (head.title == null) 0.dp else ruler.lineHeight(WidgetText.TITLE)
    val age = if (head.age == null) 0.dp else ruler.lineHeight(WidgetText.LABEL)
    return if (head.isAgeBelow) title + age else maxOf(a = title, b = age)
}

private fun WidgetRoom.heightOf(values: ChartValues): Dp =
    when (values) {
        is ChartValues.Single -> ruler.lineHeight(values.line.step)
        is ChartValues.Grid -> rowHeight(values.step) * values.rows.size
    }

private fun WidgetRoom.rowHeight(step: WidgetText): Dp = ruler.lineHeight(step) + ruler.lineHeight(WidgetText.LABEL)

private fun WidgetRoom.singleOf(
    values: List<StatValue>,
    text: SurfaceText,
): StatLine {
    val steps = listOf(WidgetText.MEDIUM, WidgetText.SMALL, WidgetText.LABEL)
    val step =
        steps.firstOrNull { ruler.lineWidth(values.first().shown(), it) <= width && ruler.lineHeight(it) <= height }
    return linesFor(values = values, count = 1, step = step ?: WidgetText.LABEL, text = text).single()
}

// A smaller step is only better than a large one that has no space for a second value.
private fun WidgetRoom.gridOf(
    values: List<StatValue>,
    height: Dp,
): ChartValues.Grid? {
    val grids =
        listOf(WidgetText.MEDIUM, WidgetText.SMALL).mapNotNull { step ->
            (MOST_CELLS downTo 1)
                .mapNotNull { columns -> gridOf(values = values, height = height, step = step, columns = columns) }
                .maxByOrNull { it.shown }
        }
    return grids.firstOrNull { it.shown > 1 || it.shown == values.size } ?: grids.maxByOrNull { it.shown }
}

private fun WidgetRoom.gridOf(
    values: List<StatValue>,
    height: Dp,
    step: WidgetText,
    columns: Int,
): ChartValues.Grid? {
    val most = (height / rowHeight(step)).toInt().coerceAtMost(MOST_CELLS)
    if (most < 1) return null
    val rows = minOf(a = most, b = (values.size + columns - 1) / columns)
    val places = rows * columns
    val isWhole = values.size <= places
    val shown = values.take(if (isWhole) places else places - 1)
    val space = (width - WidgetScale.spacing.iconGap * (columns - 1)) / columns
    val cells =
        shown.mapIndexed { index, value -> ChartValues.Cell(text = value.shown(), name = value.name, line = index) }
    val isReadable =
        shown.isNotEmpty() && columns <= values.size &&
            shown.all { ruler.lineWidth(it.shown(), step) <= space } &&
            areToldApart(shown.map { it.name.orEmpty() to ruler.visible(it.name.orEmpty(), WidgetText.LABEL, space) })
    val all = if (isWhole) cells else cells + ChartValues.Cell("+${values.size - shown.size}")
    return if (isReadable) ChartValues.Grid(step, all.chunked(columns).map(ChartValues::Row)) else null
}
