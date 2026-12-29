package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.dr460nf1r3.dragoneye.core.chart.NumberCardState
import org.dr460nf1r3.dragoneye.core.chart.data.ReducedValue
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

// Half of a phone, without the title and the padding of the card.
private val CARD = DpSize(width = 148.dp, height = 50.dp)
private val STATES = SAMPLE_LOAD.copy(color = FieldColor("thresholds", fixed = null))
private const val LONG = "v2.53.1-rc.0+build.20260310"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NumbersTest {
    @get:Rule
    val compose = createComposeRule()

    private val card = NumberCardState()

    @Test
    fun `a missing value starts at the place of a number`() {
        var values by mutableStateOf(valuesOf("web" to listOf(25.0)))
        compose.setPanel(CARD) { modifier ->
            Numbers(values = values, content = sampleStat(), window = null, card = card, modifier = modifier)
        }
        val number = compose.placeOf("25")
        compose.runOnIdle { values = valuesOf("web" to listOf(null)) }
        val missing = compose.placeOf("No data")

        assertEquals(number.left, missing.left)
        assertEquals((number.top + number.bottom).value / 2, (missing.top + missing.bottom).value / 2, 1f)
    }

    @Test
    fun `several values say their names, and how many have no space`() {
        show(valuesOf("web" to listOf(20.0), "db" to listOf(75.0), "mail" to listOf(95.0), options = STATES))

        assertTrue(compose.placeOf("web").right <= compose.placeOf("20%").left)
        compose.onNodeWithText("+2 more").assertIsDisplayed()
        compose.onNodeWithContentDescription("+2 more, state critical").assertIsDisplayed()
    }

    @Test
    fun `two values fit into the card`() {
        show(valuesOf("web" to listOf(20.0), "db" to listOf(75.0), options = STATES))

        assertTrue(compose.placeOf("75%").bottom <= CARD.height)
        compose.onAllNodesWithText("more", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a long value has two lines inside the card`() {
        show(valuesOf(LONG to listOf(20.0)), sampleStat().copy(textMode = TextMode.NAME))

        val place = compose.placeOf(LONG)
        assertTrue("$place", place.bottom <= CARD.height && place.right <= CARD.width)
        assertTrue("$place", place.height > 40.dp)
    }

    @Test
    fun `the card has a colour as long as a value is over a threshold`() {
        var values by mutableStateOf(valuesOf("web" to listOf(95.0), options = STATES))
        compose.setPanel(CARD) { modifier ->
            Numbers(
                values = values,
                content = sampleStat(),
                window = null,
                card = card,
                modifier = modifier,
            )
        }
        compose.runOnIdle { assertNotNull(card.container) }

        listOf(listOf(20.0), listOf(null)).forEach { next ->
            compose.runOnIdle { values = valuesOf("web" to next, options = STATES) }
            compose.runOnIdle { assertNull(next.joinToString(), card.container) }
        }
    }

    @Test
    fun `the worst of several values colours the card`() {
        show(valuesOf("web" to listOf(20.0), "db" to listOf(95.0), options = STATES))

        compose.runOnIdle { assertNotNull(card.container) }
    }

    private fun show(
        values: StableList<ReducedValue>,
        content: PanelContent.Stat = sampleStat(),
    ) {
        compose.setPanel(CARD) { modifier ->
            Numbers(values = values, content = content, window = null, card = card, modifier = modifier)
        }
        compose.waitForIdle()
    }
}
