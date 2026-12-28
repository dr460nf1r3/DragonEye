package org.dr460nf1r3.dragoneye.core.diagram.plane

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import org.dr460nf1r3.dragoneye.core.diagram.RefreshedPanel
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val TOLERANCE = 0.05f

/** One dp is one pixel here. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-mdpi")
internal class LargeDiagramTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var state: PlaneState
    private val scene = SampleScene()
    private val plane get() = compose.onNodeWithContentDescription("Two squares")
    private val view get() = compose.runOnIdle { state.view }
    private val fit get() = compose.runOnIdle { state.window.fit }

    @Test
    fun `the plane first shows all elements`() {
        show()

        assertEquals(fit, view)
        compose.onNodeWithText("Show all").assertIsNotEnabled()
    }

    @Test
    fun `a scene can start at another place`() {
        val space = Rect(center = Offset(x = 100f, y = 200f), radius = 1f)
        show(SampleScene(start = PlaneStart(space, largest = 4f)))

        assertEquals(4f, view.scale, TOLERANCE)
        assertEquals(100f, view.center.x, TOLERANCE)
    }

    @Test
    fun `two fingers apart make the elements larger`() {
        show()

        plane.performTouchInput { spread() }

        assertTrue("$view", view.scale > fit.scale * 2)
    }

    /** The first part of the way is the slop of Android. */
    @Test
    fun `one finger moves the plane with it`() {
        show()
        plane.performTouchInput { spread() }
        val before = view

        plane.performTouchInput {
            down(center)
            moveBy(Offset(x = -60f, y = 0f), delayMillis = 200)
            advanceEventTime(1_000)
            up()
        }

        val distance = (view.center.x - before.center.x) * before.scale
        assertTrue("$distance", distance in 30f..61f)
        assertEquals(before.scale, view.scale, TOLERANCE)
    }

    @Test
    fun `a fast finger lets the plane move on`() {
        show()
        plane.performTouchInput { spread() }
        val before = view

        plane.performTouchInput {
            swipe(start = center, end = center + Offset(x = -60f, y = 0f), durationMillis = 40)
        }

        val distance = (view.center.x - before.center.x) * before.scale
        assertTrue("$distance", distance > 120f)
    }

    @Test
    fun `a touch stops the movement`() {
        show()
        plane.performTouchInput { spread() }
        compose.mainClock.autoAdvance = false
        plane.performTouchInput {
            swipe(start = center, end = center + Offset(x = -60f, y = 0f), durationMillis = 40)
        }
        compose.mainClock.advanceTimeBy(32)

        plane.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        val stopped = state.view
        compose.mainClock.advanceTimeBy(500)

        assertEquals(stopped, state.view)
    }

    @Test
    fun `a double tap makes the place below it larger`() {
        show()

        plane.performTouchInput { doubleClick(Offset(x = 20f, y = 300f)) }

        assertEquals(fit.scale * 2, view.scale, TOLERANCE)
        assertTrue("$view", view.center.x < fit.center.x)
    }

    @Test
    fun `a double tap on the largest view shows all elements again`() {
        show()
        repeat(4) { plane.performTouchInput { doubleClick() } }
        assertEquals(8f, view.scale, TOLERANCE)

        plane.performTouchInput { doubleClick() }

        assertEquals(fit, view)
    }

    @Test
    fun `an entry of the list leads to the place of its element`() {
        openFromList("South east")

        assertEquals(READING_SCALE, view.scale, TOLERANCE)
        val square = Offset(x = 380f, y = 380f)
        assertTrue("$view", compose.runOnIdle { state.place.visible.contains(square) })
    }

    @Test
    fun `an entry leads to its place if the list was first`() {
        RefreshedPanel.startScreenReader()
        show(SampleScene(scales = PlaneScales(largestFit = 0.1f, largest = 8f)))

        compose.onNodeWithText("South east").performClick()
        compose.waitForIdle()

        assertEquals(READING_SCALE, view.scale, TOLERANCE)
        assertTrue("$view", compose.runOnIdle { state.place.visible.contains(Offset(x = 380f, y = 380f)) })
    }

    @Test
    @Config(qualifiers = "xhdpi")
    fun `a state knows the elements before its plane is on the screen`() {
        lateinit var control: PlaneControl
        compose.setContent {
            Themed {
                state = rememberPlaneState(scene)
                control = rememberPlaneControl(state)
            }
        }

        compose.runOnIdle { control.visit(scene.items.last().area) }

        assertEquals(Offset(x = 380f, y = 380f), view.center)
        assertEquals(READING_SCALE * 2, view.scale, TOLERANCE)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a large font makes that place larger`() {
        openFromList("South east")

        assertEquals(READING_SCALE * 2, view.scale, TOLERANCE)
    }

    @Test
    fun `the button shows all elements again`() {
        show()
        plane.performTouchInput { spread() }

        compose.onNodeWithText("Show all").performClick()

        assertEquals(fit, view)
    }

    @Test
    fun `a tap on an element shows its facts until a tap next to it`() {
        show()

        tap(Offset(x = 20f, y = 20f))
        compose.onNodeWithText("North west").assertIsDisplayed()
        compose.onNodeWithText("12 /s").assertIsDisplayed()

        tap(Offset(x = 200f, y = 200f))
        compose.onNodeWithText("North west").assertDoesNotExist()
    }

    @Test
    fun `the list has each element as text`() {
        show()

        compose.onNodeWithText("List").performClick()

        compose.onNodeWithText("North west").assertIsDisplayed()
        compose.onNodeWithText("South east").assertIsDisplayed()
    }

    @Test
    fun `an element of the list opens on the plane`() {
        show()
        compose.onNodeWithText("List").performClick()

        compose.onNodeWithText("South east").performClick()

        plane.assertIsDisplayed()
        compose.onNodeWithText("South east").assertIsDisplayed()
    }

    @Test
    fun `a screen reader has the gestures as actions`() {
        show()

        perform("Zoom in")
        assertEquals(fit.scale * 2, view.scale, TOLERANCE)
        perform("Move right")
        assertTrue("$view", view.center.x > fit.center.x)
        perform("Show all")
        assertEquals(fit, view)
    }

    @Test
    fun `a keyboard moves and zooms the plane`() {
        show()
        plane.performSemanticsAction(SemanticsActions.RequestFocus)

        plane.performKeyInput {
            pressKey(Key.Plus)
            pressKey(Key.DirectionDown)
        }

        assertTrue("$view", view.center.y > fit.center.y)
        plane.performKeyInput { pressKey(Key.Escape) }
        assertEquals(fit, view)
    }

    @Test
    fun `new data keeps the place that the user chose`() {
        show()
        plane.performTouchInput { spread() }
        val chosen = view

        compose.runOnIdle { state.show(SampleScene(), Density(density = 1f)) }

        assertEquals(chosen, view)
        assertNotEquals(fit, view)
    }

    private fun show(scene: DiagramScene = this.scene) {
        compose.setContent {
            Themed {
                state = rememberPlaneState(scene)
                LargeDiagram(scene, description = "Two squares", state = state)
            }
        }
        compose.waitForIdle()
    }

    private fun tap(point: Offset) {
        plane.performTouchInput { click(state.window.toScreen(point, state.view)) }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
    }

    private fun perform(label: String) {
        val actions = plane.fetchSemanticsNode().config[SemanticsActions.CustomActions]
        compose.runOnIdle { actions.single { it.label == label }.action() }
        compose.waitForIdle()
    }

    private fun openFromList(name: String) {
        show(SampleScene(scales = PlaneScales(largestFit = 0.1f, largest = 8f)))
        compose.onNodeWithText("List").performClick()
        compose.onNodeWithText(name).performClick()
        compose.waitForIdle()
    }

    private fun TouchInjectionScope.spread() {
        pinch(
            start0 = center - Offset(x = 40f, y = 0f),
            end0 = center - Offset(x = 160f, y = 0f),
            start1 = center + Offset(x = 40f, y = 0f),
            end1 = center + Offset(x = 160f, y = 0f),
        )
    }
}
