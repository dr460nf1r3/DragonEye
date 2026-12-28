package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 40

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xxhdpi")
class SeverityIconTest {
    private val durationScale =
        object : MotionDurationScale {
            override var scaleFactor = 1f
        }

    @get:Rule
    val compose = createComposeRule(ComposeUiTestConfig(effectContext = durationScale))

    private var severity by mutableStateOf(Severity.OK)

    @Test
    fun `a change takes the shape from one mark to the other`() {
        val shapes = shapesBetween()

        assertTrue("${shapes.size}", shapes.size > 1)
    }

    @Test
    fun `a change without animations is there at once`() {
        durationScale.scaleFactor = 0f

        assertTrue(shapesBetween().size <= 1)
    }

    // One colour, so the pictures can only differ in the shape. The first frame of each change can have rounded pixels.
    private fun shapesBetween(): Set<List<Boolean>> {
        compose.setContent { DragonEyeTheme(isMotionRemoved = false) { SeverityIcon(severity, color = Color.Black) } }
        val before = shape()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { severity = Severity.CRITICAL }
        val after =
            List(FRAMES) {
                compose.mainClock.advanceTimeByFrame()
                shape()
            }
        assertNotEquals(before, after.last())
        return after.toSet() - setOf(before, after.last())
    }

    private fun shape(): List<Boolean> {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return List(pixels.width * pixels.height) { pixels[it % pixels.width, it / pixels.width] == Color.Black }
    }
}
