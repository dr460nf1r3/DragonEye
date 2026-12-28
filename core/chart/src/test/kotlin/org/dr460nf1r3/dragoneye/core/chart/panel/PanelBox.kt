package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.data.fieldsOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.reduceWith
import org.dr460nf1r3.dragoneye.core.chart.data.reducedValues
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme

/** One value for each of the [series], as a panel gets it. */
internal fun valuesOf(
    vararg series: Pair<String, List<Double?>>,
    options: FieldOptions = FieldOptions(),
): StableList<ReducedValue> {
    val frames = series.map { (name, values) -> seriesOf(name, values) }
    return StableList(reducedValues(fieldsOf(*frames.toTypedArray(), panel = panelOf(options = options)), reduceWith()))
}

/** Shows a panel with exactly this [size]. */
internal fun ComposeContentTestRule.setPanel(
    size: DpSize,
    content: @Composable (Modifier) -> Unit,
) {
    setContent { DragonEyeTheme(isMotionRemoved = true) { Box { content(Modifier.size(size)) } } }
}

/** The place of the element with exactly this [text]. */
internal fun ComposeContentTestRule.placeOf(text: String): DpRect {
    val textMatcher =
        SemanticsMatcher("has the text $text") { node ->
            node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.text == text }
        }
    return onNode(textMatcher, useUnmergedTree = true).getUnclippedBoundsInRoot()
}
