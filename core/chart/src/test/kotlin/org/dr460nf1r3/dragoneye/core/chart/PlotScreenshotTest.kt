package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The plots of a whole screen with one selected mark, and a small one in German. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlotScreenshotTest(
    private val name: String,
) {
    @get:Rule
    val compose = createComposeRule()

    private val scene = LARGE.getValue(name)

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun light() {
        captureTouched("light")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-night")
    fun dark() {
        captureTouched("dark")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight", fontScale = 2f)
    fun largeText() {
        captureTouched("large_text")
    }

    @Test
    @Config(qualifiers = "w900dp-h500dp-notnight")
    fun wide() {
        captureTouched("wide")
    }

    @Test
    @Config(qualifiers = "de-w400dp-h700dp-notnight")
    fun german() {
        ShownChart(compose, scene)
        compose.onRoot().captureRoboImage("src/test/screenshots/large_${name}_german.png")
    }

    private fun captureTouched(look: String) {
        ShownChart(compose, scene).node.performTouchInput { click(center + Offset(x = 150f, y = 20f)) }
        compose.onRoot().captureRoboImage("src/test/screenshots/large_${name}_$look.png")
    }

    companion object {
        private val LARGE =
            listOf("pie", "pie_donut", "pie_below_zero", "pie_many").associateWith(PIE_SCENES::getValue) +
                listOf(
                    "bars",
                    "bars_stacked",
                    "bars_percent",
                    "bars_hosts",
                    "bars_days",
                    "bars_axis_titled",
                    "bars_axis_titled_rows",
                ).associateWith(
                    BAR_SCENES::getValue,
                )

        @JvmStatic
        @Parameters(name = "{0}")
        fun names(): List<Array<Any>> = LARGE.keys.map { arrayOf(it) }
    }
}
