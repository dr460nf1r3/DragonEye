package org.dr460nf1r3.dragoneye.core.ui.button

import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h1000dp-notnight-xhdpi")
class ButtonScreenshotTest {
    @Test
    fun light() = picture("Buttons_light") { ButtonSample() }

    @Test
    @Config(qualifiers = "w400dp-h1000dp-night-xhdpi")
    fun dark() = picture("Buttons_dark") { ButtonSample() }

    @Test
    @Config(qualifiers = "w400dp-h1500dp-xhdpi", fontScale = 2f)
    fun largeFont() = picture("Buttons_large_font") { ButtonSample() }
}
