package org.dr460nf1r3.dragoneye.core.ui.layout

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
class ContentCardScreenshotTest {
    @Test
    fun light() = picture("Cards_light") { ContentCardSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Cards_dark") { ContentCardSample() }

    @Test
    fun brandLight() = picture("Cards_brand_light", ThemeColors.BRAND) { ContentCardSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun brandDark() = picture("Cards_brand_dark", ThemeColors.BRAND) { ContentCardSample() }

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = picture("Cards_large_font") { ContentCardSample() }
}
