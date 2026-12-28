package org.dr460nf1r3.dragoneye.core.chart.plot

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.BARS
import org.dr460nf1r3.dragoneye.core.chart.LIMITS
import org.dr460nf1r3.dragoneye.core.chart.PanelChart
import org.dr460nf1r3.dragoneye.core.chart.PanelScene
import org.dr460nf1r3.dragoneye.core.chart.ShownChart
import org.dr460nf1r3.dragoneye.core.chart.barScene
import org.dr460nf1r3.dragoneye.core.chart.dayScene
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h700dp")
class BarDrawingTest {
    @get:Rule
    val compose = createComposeRule()

    private val fruit = listOf("apple", "pear")
    private val two = barScene(BARS, fruit, "sold" to listOf(14.0, 19.0), "returned" to listOf(2.0, null))
    private val hosts = List(30) { "host-$it" }
    private val many = barScene(BARS, hosts, "usage" to List(30) { it.toDouble() })

    @Test
    fun `says each category with its values`() {
        compose.showSmall(two)

        compose.onNodeWithContentDescription("Orders. apple: sold 14, returned 2. pear: sold 19").assertIsDisplayed()
    }

    @Test
    fun `says the state of a value that has a colour of a threshold`() {
        compose.showSmall(barScene(BARS, fruit, "usage" to listOf(95.0, 10.0), options = LIMITS))

        compose
            .onNodeWithContentDescription("Orders. apple: 95%, state critical. pear: 10%, state OK")
            .assertIsDisplayed()
    }

    @Test
    fun `says only the value of a single field, and the number of the other categories`() {
        compose.showSmall(many)

        compose.onNodeWithContentDescription("host-9: 9. +20 more", substring = true).assertIsDisplayed()
    }

    @Test
    fun `says the share too if the bars are percent`() {
        compose
            .showSmall(
                barScene(BARS.copy(stacking = Mode.PERCENT), fruit, "a" to listOf(3.0, 1.0), "b" to listOf(1.0, 1.0)),
            )

        compose.onNodeWithContentDescription("apple: a 3  75%, b 1  25%", substring = true).assertIsDisplayed()
    }

    @Test
    fun `says why there are no bars`() {
        compose.showSmall(PanelScene(samplePanel(BARS, title = "Orders"), sampleData()))

        compose.onNodeWithContentDescription("Orders. No data").assertIsDisplayed()
    }

    @Test
    fun `a dashboard has the categories that fit, and the number of the others`() {
        compose.showSmall(barScene(BARS, List(80) { "host-$it" }, "usage" to List(80) { it.toDouble() }))

        val more = compose.onNodeWithText(" more", substring = true, useUnmergedTree = true)
        val (text, chart) = listOf(more, compose.onRoot()).map { it.getUnclippedBoundsInRoot() }
        assertTrue("$text in $chart", text.bottom <= chart.bottom && text.top > chart.top && text.bottom > text.top)
    }

    @Test
    fun `the number of the others has its place in each height`() {
        var height by mutableStateOf(150.dp)
        compose.setContent {
            Themed {
                PanelChart(many.panel, many.data, Modifier.testTag("panel").height(height))
            }
        }

        repeat(8) { step ->
            height = 150.dp + 5.dp * step
            compose.waitForIdle()
            val text = compose.onNodeWithText(" more", substring = true, useUnmergedTree = true)
            val chart = compose.onNodeWithTag("panel").getUnclippedBoundsInRoot()
            val bounds = text.getUnclippedBoundsInRoot()
            assertTrue("$bounds in $chart", bounds.bottom <= chart.bottom && bounds.bottom - bounds.top > 10.dp)
        }
    }

    @Test
    fun `says how many values of a category are left`() {
        val fields = Array(12) { "f$it" to listOf(it.toDouble()) }
        compose.showSmall(barScene(BARS, listOf("apple"), *fields))

        compose.onNodeWithContentDescription("f9 9, +2 more", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a dashboard has no number if all categories fit`() {
        compose.showSmall(two)

        compose.onNodeWithText(" more", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a touch on an upright group reads its values out`() {
        val shown = ShownChart(compose, two.with(Orientation.VERTICAL))
        compose.onNodeWithText("No value selected").assertIsDisplayed()

        shown.node.performTouchInput { click(center + Offset(x = 100f, y = 0f)) }

        compose.onNodeWithText("pear").assertIsDisplayed()
        compose.onNodeWithText("19").assertIsDisplayed()
        compose.onNodeWithText("\u2013").assertIsDisplayed()
        assertEquals(1, shown.haptics.felt.size)
    }

    @Test
    fun `a touch on a row reads its values out, and a second one ends the selection`() {
        ShownChart(compose, two.with(Orientation.HORIZONTAL))
        row("pear").assertHeightIsAtLeast(48.dp)

        row("pear").performClick()
        row("pear").assertIsSelected()
        compose.onNodeWithText("pear").assertIsDisplayed()
        compose.onNodeWithText("19").assertIsDisplayed()

        row("pear").performClick()
        compose.onNodeWithText("No value selected").assertIsDisplayed()
    }

    @Test
    fun `names that do not fit below the bars get rows, which scroll`() {
        ShownChart(compose, many)

        compose.onNode(hasScrollAction() and hasAnyDescendant(isSelectable())).performScrollToNode(
            hasContentDescription("host-29", substring = true),
        )

        row("host-29").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `times start with the last ones, and a move shows the ones before`() {
        val shown = ShownChart(compose, dayScene(days = 40))
        shown.node.performTouchInput { click(center + Offset(x = 180f, y = 0f)) }
        compose.onNodeWithText("1970-02-09 00:00:00").assertIsDisplayed()

        shown.perform("Move left")
        shown.node.performTouchInput { click(center + Offset(x = 180f, y = 0f)) }

        compose.onNodeWithText("1970-02-09 00:00:00").assertDoesNotExist()
    }

    @Test
    fun `a dashboard still scrolls if the finger starts on the bars`() {
        compose.assertDashboardScrolls(two)
    }

    @Test
    fun `a large result has its bars after the calculation`() {
        val names = List(30_000) { "host-$it" }
        ShownChart(compose, barScene(BARS, names, "usage" to List(30_000) { 1.0 }))

        compose.waitFor("The chart has no bars") {
            compose.onAllNodes(isSelectable()).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("+20000 more").assertIsDisplayed()
    }

    @Test
    fun `the others have the worst state of their bars`() {
        val names = List(80) { "host-$it" }
        compose.showSmall(barScene(BARS, names, "usage" to List(80) { if (it == 70) 99.0 else 10.0 }, options = LIMITS))

        compose
            .onNode(hasContentDescription(" more, state critical", substring = true), useUnmergedTree = true)
            .assertIsDisplayed()
    }

    private fun PanelScene.with(orientation: Orientation) =
        copy(panel = panel.copy(content = BARS.copy(orientation = orientation)))

    private fun row(name: String) = compose.onNode(isSelectable() and hasContentDescription(name, substring = true))
}
