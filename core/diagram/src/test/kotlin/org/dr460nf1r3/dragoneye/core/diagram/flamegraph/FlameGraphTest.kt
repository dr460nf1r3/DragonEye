package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.diagram.DiagramInput
import org.dr460nf1r3.dragoneye.core.diagram.LargePanelDiagram
import org.dr460nf1r3.dragoneye.core.diagram.SampleFiles
import org.dr460nf1r3.dragoneye.core.diagram.dataOf
import org.dr460nf1r3.dragoneye.core.diagram.panelOf
import org.dr460nf1r3.dragoneye.core.diagram.scrollFrom
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

private val NAMES = listOf("total", "main", "work", "hash", "idle")
private const val DESCRIPTION =
    "Flame graph. Total: 100. Highest own values: work 40, idle 30, hash 20, main 10, total 0"

/** One dp is one pixel here, so a call with a cost of 1 is 4 pixels wide. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class FlameGraphTest {
    @get:Rule
    val compose = createComposeRule()

    private val frame =
        profileFrame(
            levels = listOf(0, 1, 2, 2, 1),
            values = listOf(100, 70, 40, 20, 30),
            own = listOf(0, 10, 40, 20, 30),
            names = NAMES,
        )
    private val graph get() = compose.onNodeWithContentDescription(DESCRIPTION)
    private val names: List<String>
        get() {
            val texts =
                compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().mapNotNull { node ->
                    node.config.getOrNull(SemanticsProperties.Text)?.run { first().text }
                }
            return texts.filter { it in NAMES }
        }

    @Test
    fun `a narrow screen starts with the functions`() {
        show()

        assertEquals(listOf("work", "idle", "hash", "main", "total"), names)
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp-mdpi")
    fun `a wide screen starts with the graph`() {
        show()

        graph.assertIsDisplayed()
    }

    @Test
    fun `a panel with only the graph starts with it`() {
        show(isGraphOnly = true)

        graph.assertIsDisplayed()
    }

    @Test
    fun `the functions can be sorted and searched`() {
        show()

        press("Total")
        waitForNames("total", "main", "work", "idle", "hash")
        press("Name")
        waitForNames("hash", "idle", "main", "total", "work")

        compose.onNode(hasSetTextAction()).performTextInput("A")
        waitForNames("hash", "main", "total")
        compose.onNode(hasSetTextAction()).performTextInput("?")
        waitFor("No function has this text in its name.")
        compose.onNodeWithText("No function has this text in its name.").assertIsDisplayed()
    }

    @Test
    fun `a touch shows the call, and the focus gives it the whole width`() {
        showGraph()

        tap(x = 350f, row = 1)
        waitFor("idle")
        compose.onNodeWithText("idle").assertIsDisplayed()
        tap(x = 100f, row = 1)
        waitFor("main")
        compose.onNodeWithText("main").assertIsDisplayed()
        compose.onNodeWithText("70 (70%)").assertIsDisplayed()
        compose.onNodeWithText("10 (10%)").assertIsDisplayed()

        compose.onNodeWithText("Focus").performClick()
        compose.waitFor(hasText("Focus") and isNotEnabled())
        tap(x = 350f, row = 1)
        waitFor("70 (70%)")
        compose.onNodeWithText("70 (70%)").assertIsDisplayed()

        compose.onNodeWithText("Reset").performClick()
        compose.waitFor(hasText("Focus") and isEnabled())
        tap(x = 350f, row = 1)
        waitFor("idle")
        compose.onNodeWithText("idle").assertIsDisplayed()
        compose.onNodeWithText("Reset").assertDoesNotExist()
    }

    @Test
    fun `a function of the list opens in the graph`() {
        show()

        press("hash")
        waitFor("Focus")

        graph.assertIsDisplayed()
        compose.onNodeWithText("hash").assertIsDisplayed()
    }

    @Test
    fun `a function of the list ends a focus on another call`() {
        showGraph()
        tap(x = 100f, row = 1)
        waitFor("Focus")
        compose.onNodeWithText("Focus").performClick()
        compose.awaitCalculation()

        press("Functions")
        press("idle")
        waitFor("Focus")

        compose.onNodeWithText("idle").assertIsDisplayed()
        compose.onNodeWithText("Reset").assertDoesNotExist()
    }

    @Test
    fun `the list and the call say what changed`() {
        val names = listOf("total", "old", "new", "slow", "fast")
        val before =
            profileFrame(
                levels = listOf(0, 1, 1, 1, 1),
                values = listOf(100, 20, 0, 40, 40),
                own = listOf(0, 20, 0, 40, 40),
                names = names,
            )
        show(before.with(laterValues = listOf(200, 0, 30, 140, 30), laterOwn = listOf(0, 0, 30, 140, 30)))

        listOf("new", "+75%", "0%", "−62.5%", "removed").forEach { text ->
            val change = hasText("Change") and hasText(text)
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(change)
            compose.onNode(change).assertExists(text)
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("slow"))
        press("slow")
        waitFor("Focus")
        compose.onNodeWithText("40 (40%)").assertIsDisplayed()
        compose.onNodeWithText("140 (70%)").assertIsDisplayed()
        compose.onNodeWithText("+75%").assertIsDisplayed()
    }

    @Test
    fun `a dashboard scrolls with a finger on the panel`() {
        val place = compose.scrollFrom(input(frame), DESCRIPTION)

        assertTrue("$place", place > 100)
    }

    @Test
    fun `the widest calls of a row have a name and an action, for a user without a touch`() {
        showGraph()

        val row = compose.onNodeWithContentDescription("main (70), idle (30)").fetchSemanticsNode()
        val actions = row.config[SemanticsActions.CustomActions]
        assertEquals(listOf("main", "idle"), actions.map { it.label.substringBefore(" ") })
        compose.runOnIdle { actions.last().action() }
        waitFor("Focus")

        compose.onNodeWithText("idle").assertIsDisplayed()
    }

    @Test
    fun `all calls of a row are reachable without a touch, five at a time`() {
        val costs = (12 downTo 1).toList()
        val names = costs.map { "f$it" }
        val many =
            profileFrame(
                levels = listOf(0) + costs.map { 1 },
                values = listOf(costs.sum()) + costs,
                own = listOf(0) + costs,
                names = listOf("all") + names,
            )
        show(many, isGraphOnly = true)

        val pages = List(3) { actionsOfRow("f").dropLast(1).also { turnPage("f") } }

        assertEquals(names.chunked(5), pages.map { page -> page.map { it.substringBefore(" ") } })
        assertEquals("After the last calls", pages.first(), actionsOfRow("f").dropLast(1))

        turnPage("f")
        val row = compose.onNodeWithContentDescription("f7 (7), f6 (6), f5 (5), f4 (4), f3 (3)", substring = true)
        val last = row.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { last.first { it.label.startsWith("f3") }.action() }
        waitFor("Focus")
        compose.onNodeWithText("f3").assertIsDisplayed()
    }

    private fun actionsOfRow(name: String): List<String> = rowActions(name).map { it.label }

    private fun turnPage(name: String) {
        val turn = rowActions(name).last()
        compose.runOnIdle { turn.action() }
        compose.waitForIdle()
    }

    private fun rowActions(name: String): List<CustomAccessibilityAction> =
        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsActions.CustomActions] }
            .single { actions -> actions.first().label.startsWith(name) }

    private fun input(
        frame: Frame,
        isGraphOnly: Boolean = false,
    ) = DiagramInput(
        panel = panelOf(FlameGraphContent(isGraphOnly)),
        data = dataOf(frame),
        zone = ZoneOffset.UTC,
        files = SampleFiles(),
    )

    private fun show(
        frame: Frame = this.frame,
        isGraphOnly: Boolean = false,
    ) {
        compose.setContent { Themed { LargePanelDiagram(input(frame, isGraphOnly)) } }
        compose.awaitCalculation()
    }

    private fun press(label: String) {
        val target = hasText(label) and hasClickAction()
        compose.waitFor(target)
        compose.onNode(target).performClick()
        compose.waitForIdle()
    }

    private fun showGraph() {
        show()
        compose.onNodeWithText("Graph").performClick()
        compose.awaitCalculation()
    }

    private fun waitForNames(vararg expected: String) =
        compose.waitFor("The names are not ${expected.toList()}") { names == expected.toList() }

    private fun waitFor(text: String) = compose.waitFor(hasText(text))

    private fun tap(
        x: Float,
        row: Int,
    ) {
        graph.performTouchInput { click(Offset(x = x, y = row * 24f + 12f)) }
        compose.waitForIdle()
    }
}
