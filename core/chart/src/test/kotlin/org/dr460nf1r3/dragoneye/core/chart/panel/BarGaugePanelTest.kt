package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import org.dr460nf1r3.dragoneye.core.chart.data.shareOf
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleBarGauge
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.DisplayMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.NamePlacement
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.BarGauge.ValueMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val WIDE = DpSize(width = 300.dp, height = 200.dp)

// The lowest card of a bar gauge has 7 units of 38 dp, without its gap, its title and its padding.
private val PHONE_CARD = DpSize(width = 336.dp, height = 202.dp)
private val TALL = DpSize(width = 200.dp, height = 300.dp)

/**
 * Some cases are ported from packages/grafana-ui/src/components/BarGauge/BarGauge.test.tsx of
 * Grafana 13.4.0 (Apache-2.0). A row of the app always has space for the name above it.
 */
@RunWith(RobolectricTestRunner::class)
class BarGaugePanelTest {
    @get:Rule
    val compose = createComposeRule()

    private val horizontal = sampleBarGauge(DisplayMode.BASIC)

    @Test
    fun `the bar has the part of the range that the value has`() {
        assertEquals(0.4f, shareOf(40.0, min = 0.0, max = 100.0))
        assertEquals(0.5f, shareOf(75.0, min = 50.0, max = 100.0))
        assertEquals(0.5f, shareOf(0.0, min = -30.0, max = 30.0))
        assertEquals(1f, shareOf(30.0, min = -30.0, max = 30.0))
    }

    @Test
    fun `the name is above the bar unless the dashboard moves it`() {
        show(horizontal, WIDE)

        assertTrue(compose.placeOf("web").bottom <= compose.placeOf("25").top)
    }

    @Test
    fun `the name can be on the left side with at most a part of the width`() {
        show(
            horizontal.copy(namePlacement = NamePlacement.LEFT),
            WIDE,
            name = "a very long name of a server ".repeat(4),
        )
        val name = compose.placeOf("a very long name of a server ".repeat(4))

        assertTrue(name.right <= compose.placeOf("25").left)
        assertTrue("${name.width}", name.width <= WIDE.width * 0.4f)
    }

    @Test
    fun `the value can be hidden`() {
        show(horizontal.copy(valueMode = ValueMode.HIDDEN), WIDE)

        compose.onAllNodesWithText("25").assertCountEquals(0)
        assertTrue(compose.placeOf("web").width > 0.dp)
    }

    @Test
    fun `a wide panel has its bars next to each other`() {
        show(horizontal.copy(orientation = Orientation.AUTO), WIDE)

        assertTrue(compose.placeOf("web").right <= compose.placeOf("db").left)
        assertTrue(compose.placeOf("25").bottom < compose.placeOf("web").top)
    }

    @Test
    fun `a tall panel has its bars below each other`() {
        show(horizontal.copy(orientation = Orientation.AUTO), TALL)

        assertTrue(compose.placeOf("web").bottom <= compose.placeOf("db").top)
    }

    @Test
    fun `the card of a phone shows four values completely`() {
        val values = valuesOf(*Array(4) { "web-$it" to listOf(25.0 + it) })
        compose.setPanel(PHONE_CARD) { modifier ->
            BarGaugePanel(values = values, content = horizontal, onPoint = null, modifier = modifier)
        }

        assertTrue(compose.placeOf("28").bottom <= PHONE_CARD.height)
    }

    private fun shareOf(
        value: Double,
        min: Double,
        max: Double,
    ) = valuesOf("a" to listOf(value), options = FieldOptions(min = min, max = max))
        .single()
        .field
        .shareOf(value)

    private fun show(
        content: PanelContent.BarGauge,
        size: DpSize,
        name: String = "web",
    ) {
        val values = valuesOf(name to listOf(25.0), "db" to listOf(50.0))
        compose.setPanel(size) { modifier ->
            BarGaugePanel(values = values, content = content, onPoint = null, modifier = modifier)
        }
    }
}
