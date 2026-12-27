package org.dr460nf1r3.dragoneye

import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartScreenScreenshotTest {
    @Test
    @Config(qualifiers = "notnight")
    fun light() = capture("StartScreen_light")

    @Test
    @Config(qualifiers = "night")
    fun dark() = capture("StartScreen_dark")

    private fun capture(name: String) =
        captureRoboImage("src/test/screenshots/$name.png") {
            DragonEyeTheme(isMotionRemoved = false) { StartScreen() }
        }
}
