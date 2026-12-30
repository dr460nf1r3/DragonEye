package org.dr460nf1r3.dragoneye.shell

import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DataLeftNoticeScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h500dp-night-xhdpi")
    fun `above a screen`() = capture("DataLeft")

    @Test
    @Config(qualifiers = "de-w400dp-h500dp-night-xhdpi")
    fun `in German`() = capture("DataLeft_german_dark")

    @Test
    @Config(qualifiers = "w400dp-h900dp-notnight-xhdpi", fontScale = 2f)
    fun `large font`() = capture("DataLeft_large_font")

    private fun capture(name: String) =
        picture(name) {
            DataLeftNotice(isLeft = true) {
                EmptyState(title = "Content", explanation = "The screen below the notice")
            }
        }
}
