package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertsOf
import org.dr460nf1r3.dragoneye.feature.alerts.action.SelectedAction
import org.dr460nf1r3.dragoneye.feature.alerts.action.SilenceChoice
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.rowKey
import org.dr460nf1r3.dragoneye.feature.alerts.screenPicture
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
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
class SelectionScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val selected = listOf(ALERTS[0], ALERTS[2])

    @Test
    fun light() = screen("Selection_phone")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Selection_dark")

    @Test
    @Config(qualifiers = GERMAN + "w360dp-h1100dp-night-xhdpi", fontScale = 2f)
    fun largeFontInGerman() = screen("Selection_large_font_german_dark")

    @Test
    fun failed() =
        screen(
            "Selection_failed",
            ActionState(
                notice =
                    ActionNotice.DoneEach(
                        action = AlertAction.Acknowledge(selected),
                        alerts = 0,
                        end = null,
                        placed = emptyList(),
                        failed = selected.map { SelectedAction.Failed(PROFILE, it, StackError.Forbidden(null)) },
                    ),
            ),
        )

    @Test
    fun sheet() = screen("Selection_sheet", sheetState())

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun sheetInDark() = screen("Selection_sheet_dark", sheetState())

    private fun sheetState() =
        ActionState(choice = SilenceChoice.Each(listOf(AlertsOf(PROFILE.id, selected)), matched = 2, openedAt = NOW))

    private fun screen(
        name: String,
        running: ActionState = ActionState(),
    ) = compose.screenPicture(name) {
        val content = listState() as AlertListState.Content
        AlertListScreen(
            state = content.copy(selection = selected.mapTo(mutableSetOf()) { PROFILE.id.rowKey(it.fingerprint) }),
            running = running,
            actions = AlertListActions(),
            zone = ZoneOffset.UTC,
        )
    }
}
