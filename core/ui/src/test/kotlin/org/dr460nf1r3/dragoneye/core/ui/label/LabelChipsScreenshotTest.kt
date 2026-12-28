package org.dr460nf1r3.dragoneye.core.ui.label

import androidx.compose.material3.Surface
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h480dp-xhdpi")
class LabelChipsScreenshotTest {
    @Test
    fun light() = capture("Labels_light")

    @Test
    @Config(qualifiers = "+night")
    fun dark() = capture("Labels_dark")

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = capture("Labels_large_font")

    private fun capture(name: String) =
        captureRoboImage("src/test/screenshots/$name.png") {
            DragonEyeTheme(isMotionRemoved = true) { Surface { SampleLabels() } }
        }
}
