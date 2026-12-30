package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimeDialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun phone() = dialog("Time")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = dialog("Time_dark")

    private fun dialog(name: String) =
        compose.windowPicture(name) {
            TimeDialog(title = "Starts at", time = LocalTime.of(22, 0), onChoose = {}, onDismiss = {})
        }
}
