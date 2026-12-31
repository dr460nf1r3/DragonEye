package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class LogLineSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun light() = sheet("Sheet_light")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = sheet("Sheet_dark")

    @Test
    @Config(fontScale = 2f)
    fun `large font`() = sheet("Sheet_large_font")

    @Test
    @Config(qualifiers = WIDE)
    fun `wide window`() = sheet("Sheet_wide")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = sheet("Sheet_german")

    private fun sheet(name: String) =
        compose.windowPicture(name) {
            LogLineSheet(line = DETAILED_LINE, zone = ZoneOffset.UTC, onDismiss = {}, onShowSurrounding = {})
        }
}
