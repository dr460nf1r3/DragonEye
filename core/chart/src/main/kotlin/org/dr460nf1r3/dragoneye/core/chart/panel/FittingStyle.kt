package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** The styles for a value, from the largest one. */
internal fun Typography.valueStyles(): StableList<TextStyle> =
    listOf(
        displayLargeEmphasized,
        displayMediumEmphasized,
        displaySmallEmphasized,
        headlineMediumEmphasized,
        titleLargeEmphasized,
        titleMediumEmphasized,
        labelLargeEmphasized,
        labelMediumEmphasized,
    ).inOwnDirection()

/** The styles for the value of a low card, from the usual one to the smallest one that is still easy to read. */
internal fun Typography.numberStyles(): StableList<TextStyle> =
    listOf(headlineMediumEmphasized, titleLargeEmphasized, titleMediumEmphasized).inOwnDirection()

private fun List<TextStyle>.inOwnDirection() = StableList(map { it.copy(textDirection = TextDirection.ContentOrLtr) })

// Each text is measured on the main thread. A shorter one is seldom wider than all of these.
private const val MEASURED_TEXTS = 50

/** The largest style in which all [texts] fit in the [space]. Equal values next to each other have equal sizes. */
internal fun List<TextStyle>.fitting(
    texts: List<String>,
    space: DpSize,
    measurer: TextMeasurer,
    density: Density,
): TextStyle {
    val longest =
        texts
            .asSequence()
            .distinct()
            .sortedByDescending { it.length }
            .take(MEASURED_TEXTS)
            .toList()
    return with(density) {
        firstOrNull { style ->
            longest.all { text ->
                val size = measurer.measure(text = text, style = style, maxLines = 1, constraints = Constraints()).size
                size.width <= space.width.toPx() && size.height <= space.height.toPx()
            }
        } ?: last()
    }
}
