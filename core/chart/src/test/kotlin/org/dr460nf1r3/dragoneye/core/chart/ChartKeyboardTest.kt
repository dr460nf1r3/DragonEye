package org.dr460nf1r3.dragoneye.core.chart

import android.view.KeyboardShortcutGroup
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.view.KeyEvent as NativeKeyEvent

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h700dp")
class ChartKeyboardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var shown: ShownChart

    @Before
    fun focusChart() {
        shown = ShownChart(compose, HOURLY)
        shown.node.performSemanticsAction(SemanticsActions.RequestFocus)
        shown.node.assertIsFocused()
    }

    @Test
    fun `the arrows move the cursor from sample to sample`() {
        press(Key.DirectionLeft)
        assertCursor("2026-03-10 12:00:00")

        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        assertCursor("2026-03-10 10:00:00")

        repeat(5) { press(Key.DirectionRight) }
        assertCursor("2026-03-10 12:00:00")
    }

    @Test
    fun `the arrows with Shift move the time`() {
        press(Key.DirectionRight, isShifted = true)
        assertEquals(minutes(from = 90, to = 270), shown.viewport)

        press(Key.DirectionLeft, isShifted = true)
        assertEquals(SAMPLE_RANGE, shown.viewport)
    }

    @Test
    fun `plus and minus zoom around the cursor`() {
        press(Key.Equals, isShifted = true)
        assertEquals(minutes(from = 45, to = 135), shown.viewport)
        press(Key.Minus)
        assertEquals(SAMPLE_RANGE, shown.viewport)

        press(Key.DirectionRight)
        press(Key.Plus)
        assertEquals(minutes(from = 0, to = 90), shown.viewport)
    }

    @Test
    fun `escape hides the cursor, and then belongs to the screen again`() {
        press(Key.DirectionLeft)
        assertEquals(true, isUsed(NativeKeyEvent.KEYCODE_ESCAPE))
        assertCursor("Last")
        assertEquals(false, isUsed(NativeKeyEvent.KEYCODE_ESCAPE))
    }

    @Test
    fun `the keys of the events belong to the screen if they have nothing to do`() {
        val pressed = listOf(NativeKeyEvent.KEYCODE_A, NativeKeyEvent.KEYCODE_E).map(::isUsed)

        assertEquals(listOf(false, false), pressed)
        assertEquals(false, shortcuts().flatMap { it.items }.any { it.label == "Add annotation" })
    }

    @Test
    fun `Android lists the keys while the chart is on the screen`() {
        val group = shortcuts().single { it.label == "Chart" }

        val zoom = group.items.single { it.label == "Zoom in" }
        assertEquals(NativeKeyEvent.KEYCODE_PLUS, zoom.keycode)
        val later = group.items.single { it.label == "Show later time" }
        assertEquals(NativeKeyEvent.META_SHIFT_ON, later.modifiers)

        compose.runOnUiThread { compose.activity.setContentView(View(compose.activity)) }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), shortcuts().map { "${it.label}" }.filter { it == "Chart" })
    }

    private fun shortcuts(): List<KeyboardShortcutGroup> =
        mutableListOf<KeyboardShortcutGroup>().also { groups ->
            compose.runOnUiThread {
                compose.activity.window.callback
                    .onProvideKeyboardShortcuts(groups, null, 0)
            }
        }

    private fun press(
        key: Key,
        isShifted: Boolean = false,
    ) {
        shown.node.performKeyInput { if (isShifted) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key) }
    }

    // The result says whether the chart used the key.
    private fun isUsed(key: Int): Boolean =
        shown.node.performKeyPress(KeyEvent(NativeKeyEvent(NativeKeyEvent.ACTION_DOWN, key)))

    private fun assertCursor(title: String) {
        compose.onNodeWithText(title).assertIsDisplayed()
    }
}
