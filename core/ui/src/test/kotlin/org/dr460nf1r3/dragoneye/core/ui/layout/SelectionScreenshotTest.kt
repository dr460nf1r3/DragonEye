package org.dr460nf1r3.dragoneye.core.ui.layout

import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class SelectionScreenshotTest {
    @Test
    fun light() = picture("Selection_light") { SelectionSample(isSelected = { it == 1 }) }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Selection_dark") { SelectionSample(isSelected = { it == 1 }) }

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun largeFontInGerman() = picture("Selection_large_font_german") { SelectionSample(isSelected = { true }) }
}
