package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext
import androidx.glance.LocalSize

private const val AGE_LINES = 2

@Composable
internal fun widgetRoom(): WidgetRoom {
    val context = LocalContext.current
    val ruler = remember(context) { WidgetRuler(context) }
    return WidgetRoom(ruler, LocalSize.current)
}

/** The space of a widget, and the one rule that divides it. The value always has a place. */
internal class WidgetRoom(
    val ruler: WidgetRuler,
    size: DpSize,
) {
    val isRow: Boolean = size.height < WidgetScale.lowCard.height

    val horizontalPadding: Dp =
        if (size.height < WidgetScale.card.height) WidgetScale.spacing.itemGap else WidgetScale.spacing.cardPadding

    // One line is in the middle of a row, so it has more space around it than this.
    val verticalPadding: Dp = if (isRow) WidgetScale.spacing.lineGap else horizontalPadding

    val width: Dp = size.width - horizontalPadding * 2
    private val height: Dp = size.height - verticalPadding * 2

    // Also without the clock, so a value that gets old does not move the other parts.
    private val ageWidth: Dp = width - WidgetScale.smallMarkSize - WidgetScale.spacing.lineGap

    val topRole: WidgetText = if (isRow) WidgetText.LABEL else WidgetText.TITLE

    /**
     * Takes the first of the [choices] that leaves space for a value of the step [WidgetText.MEDIUM], and then the
     * largest step that fits. The last resort is the value alone, also in a smaller step. The value has a [widthOf]
     * each step.
     */
    fun arrange(
        choices: List<Surroundings>,
        largest: WidgetText = WidgetText.HERO,
        widthOf: (WidgetText) -> Dp,
    ): Arrangement {
        val steps =
            WidgetText.STEPS.filter { it >= largest && widthOf(it) <= width }.ifEmpty { listOf(WidgetText.LABEL) }
        val readable = steps.filter { it <= WidgetText.MEDIUM }.ifEmpty { steps }
        return choices.firstNotNullOfOrNull { choice -> arrange(choice, readable) }
            ?: arrange(Surroundings(), steps)
            ?: Arrangement(Surroundings(), WidgetText.LABEL, height)
    }

    /** How many lines of the [role] fit into the [height], which is at least one. */
    fun lines(
        role: WidgetText,
        height: Dp = this.height,
    ): Int = (height / ruler.lineHeight(role)).toInt().coerceAtLeast(1)

    /** The role for a text that is alone in the widget. It is null if no role shows the whole [text]. */
    fun roleOf(text: String): WidgetText? =
        listOf(WidgetText.TITLE, WidgetText.LABEL).firstOrNull { role ->
            ruler.areWordsWhole(text, role, width) && ruler.height(text, role, width) <= height
        }

    private fun arrange(
        around: Surroundings,
        steps: List<WidgetText>,
    ): Arrangement? {
        val hasSpaceForAge =
            around.age == null ||
                ruler.fits(text = around.age, role = WidgetText.LABEL, width = ageWidth, lines = AGE_LINES)
        if (!hasSpaceForAge) return null
        val top = if (around.top == null) 0.dp else ruler.lineHeight(topRole)
        val bottom = around.age?.let { ruler.height(it, WidgetText.LABEL, ageWidth) } ?: 0.dp
        val left = height - top - bottom
        return steps.firstOrNull { ruler.lineHeight(it) <= left }?.let { Arrangement(around, step = it, height = left) }
    }
}
