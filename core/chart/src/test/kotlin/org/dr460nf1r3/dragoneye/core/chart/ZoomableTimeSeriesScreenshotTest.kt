package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ZoomableTimeSeriesScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w400dp-h700dp-notnight")
    fun light() {
        captureCursor("light")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp-night")
    fun dark() {
        captureCursor("dark")
    }

    @Test
    @Config(qualifiers = "ar-rXB-w400dp-h700dp-notnight", fontScale = 2f)
    fun largeTextFromRightToLeft() {
        captureCursor("large_text_rtl")
    }

    private fun captureCursor(name: String) {
        val scene = SCENES.getValue("time_series_gaps")
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = false) {
                Surface {
                    ZoomableTimeSeries(
                        panel = scene.panel,
                        data = scene.data,
                        viewport = SAMPLE_RANGE,
                        onViewportChange = {},
                        modifier = Modifier.padding(12.dp),
                        zone = ZoneOffset.UTC,
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("requests", substring = true).performTouchInput { click() }
        compose.onRoot().captureRoboImage("src/test/screenshots/zoomable_$name.png")
    }
}
