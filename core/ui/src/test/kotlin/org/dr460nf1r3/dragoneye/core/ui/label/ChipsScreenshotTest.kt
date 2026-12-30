package org.dr460nf1r3.dragoneye.core.ui.label

import org.dr460nf1r3.dragoneye.core.model.ThemeColors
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
class ChipsScreenshotTest {
    @Test
    fun light() = picture("Chips_light") { ChipSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Chips_dark") { ChipSample() }

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = picture("Chips_large_font") { ChipSample() }

    @Test
    fun areas() = picture("Pill_areas_light") { PillAreasSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun areasInDark() = picture("Pill_areas_dark") { PillAreasSample() }

    @Test
    fun areasOfTheBrand() = picture("Pill_areas_brand_light", ThemeColors.BRAND) { PillAreasSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun areasOfTheBrandInDark() = picture("Pill_areas_brand_dark", ThemeColors.BRAND) { PillAreasSample() }
}
