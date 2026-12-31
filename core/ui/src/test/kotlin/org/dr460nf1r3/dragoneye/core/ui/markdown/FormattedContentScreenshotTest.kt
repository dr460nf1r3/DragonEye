package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.address.AddressOpener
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
class FormattedContentScreenshotTest {
    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = sample("FormattedText_dark")

    @Test
    @Config(qualifiers = PHONE)
    fun light() = sample("FormattedText_light")

    @Test
    @Config(qualifiers = "w320dp-h1400dp-night-xhdpi", fontScale = 2f)
    fun `large font`() = sample("FormattedText_large_font")

    private fun sample(name: String) =
        picture(name) {
            CompositionLocalProvider(LocalUriHandler provides AddressOpener {}) {
                SampleText(Modifier.padding(16.dp))
            }
        }
}
