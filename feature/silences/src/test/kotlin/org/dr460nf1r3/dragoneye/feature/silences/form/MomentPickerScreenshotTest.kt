package org.dr460nf1r3.dragoneye.feature.silences.form

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZonedDateTime

// The picker marks the real current day, so its month is not in the image.
private val PAST = ZonedDateTime.parse("2026-03-14T18:30:00Z")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MomentPickerScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = PHONE)
    fun phone() = steps("End")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = steps("End_dark")

    private fun steps(name: String) {
        compose.windowPicture("${name}_date") {
            MomentPicker(title = "End time", moment = PAST, onChoose = {}, onDismiss = {})
        }
        compose.onNodeWithText("OK").performClick()
        compose.windowPicture("${name}_time")
    }
}
