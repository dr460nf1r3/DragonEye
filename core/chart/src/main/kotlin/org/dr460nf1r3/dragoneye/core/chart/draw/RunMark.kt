package org.dr460nf1r3.dragoneye.core.chart.draw

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.data.worst
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

private val EDGE = 2.dp
private const val LARGEST_SHARE = 0.8f

/** The [mark] of several blocks that are too narrow for one of their own. It is on an area with their colour. */
internal data class RunMark(
    val mark: StateMark,
    val background: Color,
    val radius: Float,
    val color: Color,
)

/**
 * One mark for each run of blocks with the same problem, in the middle of the run. Where two of them would be over each
 * other, only the one of the worse state is there.
 */
internal fun runMarksOf(
    blocks: List<TimelineBlock>,
    area: Rect,
    text: PlotText,
): List<RunMark> {
    val runs = runsOf(blocks).filter { run -> run.all { it.content.mark == null } }
    val marks = mutableListOf<RunMark>()
    var left = runs
    while (left.isNotEmpty()) {
        val worst = left.map { it.first().severity }.worst()
        val (next, others) = left.partition { it.first().severity == worst }
        next.map { runMark(it, area, text) }.filterTo(marks) { mark -> marks.none(mark::isOver) }
        left = others
    }
    return marks
}

private val TimelineBlock.severity: Severity? get() = content.severity
private val TimelineBlock.isFine: Boolean get() = severity == null || severity == Severity.OK

private fun runsOf(blocks: List<TimelineBlock>): List<List<TimelineBlock>> {
    val runs = mutableListOf<MutableList<TimelineBlock>>()
    for (block in blocks) {
        val run = runs.lastOrNull()?.takeIf { it.last().severity == block.severity }
        if (run == null) runs += mutableListOf(block) else run += block
    }
    return runs.filterNot { it.first().isFine }
}

private fun runMark(
    run: List<TimelineBlock>,
    area: Rect,
    text: PlotText,
): RunMark {
    val first = run.first()
    val diameter = minOf(a = text.lineHeight * STATE_SHARE, b = first.area.height * LARGEST_SHARE)
    val radius = diameter / 2 + text.pixels(EDGE)
    val middle = (first.area.left + run.last().area.right) / 2
    val mark =
        StateMark(
            severity = checkNotNull(first.severity),
            center =
                Offset(
                    x =
                        middle
                            .coerceAtMost(area.right - radius)
                            .coerceAtLeast(area.left + radius),
                    y = first.area.center.y,
                ),
            diameter = diameter,
        )
    return RunMark(mark = mark, background = first.fill, radius = radius, color = first.textColor)
}

private fun RunMark.isOver(other: RunMark): Boolean =
    (mark.center - other.mark.center).getDistance() < radius + other.radius

internal fun DrawScope.drawRunMark(shown: RunMark) {
    drawCircle(shown.background, radius = shown.radius, center = shown.mark.center)
    drawStateMark(shown.mark, shown.color)
}
