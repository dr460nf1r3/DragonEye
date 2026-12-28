package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LayoutScreenshotTest {
    @Test
    fun light() = picture("Layout_light") { LayoutSample(hasPane = false) }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Layout_dark") { LayoutSample(hasPane = false) }

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = picture("Layout_large_font") { LayoutSample(hasPane = false) }

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = picture("Layout_wide") { LayoutSample(hasPane = true) }

    @Test
    fun card() = picture("Layout_card") { SampleFacts(Modifier.padding(16.dp)) }

    @Test
    @Config(fontScale = 2f)
    fun cardInLargeFont() = picture("Layout_card_large_font") { SampleFacts(Modifier.padding(16.dp)) }
}
