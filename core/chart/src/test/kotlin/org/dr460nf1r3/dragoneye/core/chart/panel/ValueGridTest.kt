package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val PANEL = DpSize(width = 300.dp, height = 200.dp)

/**
 * The cases are ported from packages/grafana-ui/src/components/VizRepeater/VizRepeater.test.tsx of
 * Grafana 13.4.0 (Apache-2.0). An item of the app has whole pixels.
 */
@RunWith(RobolectricTestRunner::class)
class ValueGridTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `horizontal items have the full width and share the height`() {
        val (first, second, third) = placesWith(Orientation.HORIZONTAL)

        assertEquals(DpSize(width = 300.dp, height = 61.dp), first.run { DpSize(width, height) })
        assertEquals(listOf(0.dp, 69.dp, 138.dp), listOf(first, second, third).map { it.top })
    }

    @Test
    fun `vertical items have the full height and share the width`() {
        val (first, second, third) = placesWith(Orientation.VERTICAL)

        assertEquals(DpSize(width = 94.dp, height = 200.dp), first.run { DpSize(width, height) })
        assertEquals(listOf(0.dp, 102.dp, 204.dp), listOf(first, second, third).map { it.left })
    }

    @Test
    fun `an item is never smaller than the minimum`() {
        val minimum = DpSize(width = 200.dp, height = 90.dp)

        assertEquals(listOf(0.dp, 208.dp, 416.dp), placesWith(Orientation.VERTICAL, minimum).map { it.left })
    }

    @Test
    fun `rows with a minimum height go below the panel`() {
        val minimum = DpSize(width = 200.dp, height = 90.dp)

        assertEquals(listOf(0.dp, 98.dp, 196.dp), placesWith(Orientation.HORIZONTAL, minimum).map { it.top })
    }

    private fun placesWith(
        orientation: Orientation,
        minimum: DpSize = DpSize.Zero,
    ): List<DpRect> {
        val names = listOf("A", "B", "C")
        val values = valuesOf(*names.map { it to listOf(1.0) }.toTypedArray())
        compose.setPanel(PANEL) { modifier ->
            ValueGrid(
                values = values,
                orientation = orientation,
                minimum = minimum,
                onPoint = null,
                modifier = modifier,
            ) {
                value,
                size,
                ->
                Box(Modifier.size(size).testTag(value.name))
            }
        }
        return names.map { compose.onNodeWithTag(it).getUnclippedBoundsInRoot() }
    }
}
