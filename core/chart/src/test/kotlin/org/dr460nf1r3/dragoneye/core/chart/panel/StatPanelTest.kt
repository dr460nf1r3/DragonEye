package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.PercentChangeColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val SQUARE = DpSize(width = 300.dp, height = 300.dp)
private val WIDE = DpSize(width = 300.dp, height = 100.dp)

/**
 * Some cases are ported from packages/grafana-ui/src/components/BigValue/BigValueLayout.test.tsx of
 * Grafana 13.4.0 (Apache-2.0).
 */
@RunWith(RobolectricTestRunner::class)
class StatPanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val named = sampleStat(hasSparkline = false).copy(textMode = TextMode.VALUE_AND_NAME)

    @Test
    fun `a square panel has the name above the value`() {
        show(named, SQUARE)

        assertTrue(compose.placeOf("web").bottom <= compose.placeOf("25").top)
    }

    @Test
    fun `a wide panel has the name next to the value`() {
        show(named, WIDE)

        assertTrue(compose.placeOf("web").right <= compose.placeOf("25").left)
        assertTrue(compose.placeOf("web").top < compose.placeOf("25").bottom)
    }

    @Test
    fun `the dashboard can turn off the wide layout`() {
        show(named.copy(hasWideLayout = false), WIDE)

        assertTrue(compose.placeOf("web").bottom <= compose.placeOf("25").top)
    }

    @Test
    fun `a single value has no name`() {
        show(sampleStat(), SQUARE)

        compose.onAllNodesWithText("web").assertCountEquals(0)
    }

    @Test
    fun `a change makes the value smaller in a wide layout`() {
        assertSmallerWithChange(named)
    }

    @Test
    fun `a change makes the value smaller without the wide layout`() {
        assertSmallerWithChange(named.copy(hasWideLayout = false))
    }

    private fun assertSmallerWithChange(content: PanelContent.Stat) {
        var shown by mutableStateOf(content)
        val values = valuesOf("web" to listOf(20.0, 25.0))
        compose.setPanel(WIDE) { modifier ->
            StatPanel(values = values, content = shown, window = null, onPoint = null, modifier = modifier)
        }
        val before = compose.placeOf("25").height
        compose.runOnIdle { shown = content.copy(percentChange = PercentChangeColor.STANDARD) }

        assertTrue(compose.placeOf("25").height < before)
    }

    private fun show(
        content: PanelContent.Stat,
        size: DpSize,
    ) {
        compose.setPanel(size) { modifier ->
            StatPanel(
                values = valuesOf("web" to listOf(25.0)),
                content = content,
                window = null,
                onPoint = null,
                modifier = modifier,
            )
        }
    }
}
