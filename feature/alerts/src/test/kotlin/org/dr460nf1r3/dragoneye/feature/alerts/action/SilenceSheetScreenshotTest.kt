package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.Submission
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListActions
import org.dr460nf1r3.dragoneye.feature.alerts.list.AlertListScreen
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.screenPicture
import org.dr460nf1r3.dragoneye.feature.alerts.silenceChoice
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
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
class SilenceSheetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val one = silenceChoice()
    private val question =
        ActionState.Question(ActionEvent.Confirm(ACKNOWLEDGE_ALL), Submission.NeedsConfirmation(alerts = 24))

    @Test
    fun sheet() = window("Sheet_phone", ActionState(choice = one))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = window("Sheet_dark", ActionState(choice = one))

    @Test
    fun leftOut() = window("Sheet_left_out", ActionState(choice = one.copy(leftOut = listOf("zone"))))

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = window("Sheet_wide", ActionState(choice = one))

    @Test
    @Config(qualifiers = "w400dp-h1300dp-xhdpi", fontScale = 2f)
    fun largeFont() =
        picture("Sheet_large_font") {
            SilenceForm(
                choice = one,
                zone = ZoneOffset.UTC,
                onSilence = { _, _ -> },
                onEdit = { _, _ -> },
                onClose = {},
            )
        }

    @Test
    fun confirmation() = window("Confirmation_phone", ActionState(question = question))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun confirmationInDark() = window("Confirmation_dark", ActionState(question = question))

    @Test
    @Config(fontScale = 2f)
    fun confirmationInLargeFont() = window("Confirmation_large_font", ActionState(question = question))

    private fun window(
        name: String,
        running: ActionState,
    ) = compose.screenPicture(name) {
        AlertListScreen(state = listState(), running = running, actions = AlertListActions(), zone = ZoneOffset.UTC)
    }

    private companion object {
        val ACKNOWLEDGE_ALL =
            Attempt(
                profile = PROFILE,
                firing = ALERTS,
                action = AlertAction.Acknowledge(ALERTS),
            )
    }
}
