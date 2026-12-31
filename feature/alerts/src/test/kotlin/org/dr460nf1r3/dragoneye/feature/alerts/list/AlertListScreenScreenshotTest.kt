package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.ui.layout.LocalAssistant
import org.dr460nf1r3.dragoneye.feature.alerts.ACKNOWLEDGED
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionNotice
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.keptAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.listState
import org.dr460nf1r3.dragoneye.feature.alerts.loaded
import org.dr460nf1r3.dragoneye.feature.alerts.matcher
import org.dr460nf1r3.dragoneye.feature.alerts.screenPicture
import org.dr460nf1r3.dragoneye.feature.alerts.show
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.highContrastPicture
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private val KEPT = listState(keptAlerts())

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class AlertListScreenScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun phone() = screen("List_phone")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("List_dark")

    @Test
    @Config(qualifiers = "w400dp-h1600dp-xhdpi", fontScale = 2f)
    fun largeFont() = screen("List_large_font")

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("List_wide")

    @Test
    @DocumentationImage
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun german() = screen("List_german")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `high contrast`() = highContrastPicture("List_high_contrast") { Content() }

    @Test
    fun `DragonEye colours`() = picture("List_brand", ThemeColors.BRAND) { Content() }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun `DragonEye colours in the dark theme`() = screen("List_brand_dark")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun withAssistant() =
        picture("List_assistant", ThemeColors.BRAND) {
            CompositionLocalProvider(LocalAssistant provides {}) { Content() }
        }

    @Test
    fun grouped() =
        screen(
            name = "List_grouped",
            state =
                listState(
                    choice =
                        ListChoice(groupBy = listOf("job", "severity"))
                            .withSeverity(AlertSeverity.CRITICAL)
                            .withSeverity(AlertSeverity.WARNING)
                            .withMatcher(matcher(name = "instance", pattern = "(web|db)-.*")),
                ),
        )

    @Test
    fun empty() = screen("List_empty", listState(loaded(emptyList())))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun noMatch() = screen("List_no_match", listState(choice = ListChoice().withReceiver("nobody")))

    @Test
    fun allSilenced() = screen("List_all_silenced", listState(loaded(ALERTS.slice(listOf(1)))))

    @Test
    fun error() = screen("List_error", AlertListState.Failed(StackError.Unreachable))

    @Test
    fun noAlertmanager() = screen("List_no_alertmanager", AlertListState.NoAlertmanager)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun kept() = screen("List_kept", KEPT)

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun keptInGerman() = screen("List_kept_german_dark", KEPT)

    @Test
    fun keptAndEmpty() = screen("List_kept_empty", listState(keptAlerts(emptyList())))

    @Test
    @Config(qualifiers = "w400dp-h1600dp-xhdpi", fontScale = 2f)
    fun keptWithLargeFont() = screen("List_kept_large_font", KEPT)

    @Test
    fun keptAndSilenced() = screen("List_kept_all_silenced", listState(keptAlerts(ALERTS.slice(listOf(1)))))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun keptAndSilencedInGerman() =
        screen("List_kept_all_silenced_german_dark", listState(keptAlerts(ALERTS.slice(listOf(1)))))

    @Test
    fun withoutSilences() =
        screen("List_no_silences", listState(loaded().copy(silences = emptyMap(), problem = StackError.Unreachable)))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun refusedWithoutNetwork() =
        window(
            name = "List_refused_german",
            running =
                ActionState(
                    notice =
                        ActionNotice.Failed(ACKNOWLEDGED.attempt, StackError.NoNetwork(NetworkState.NONE)),
                ),
        )

    @Test
    fun undo() = window("List_undo", ActionState(notice = ACKNOWLEDGED))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun undoInDark() = window("List_undo_dark", ActionState(notice = ACKNOWLEDGED))

    @Test
    @Config(fontScale = 2f)
    fun refused() =
        window(
            name = "List_viewer_large_font",
            running = ActionState(notice = ActionNotice.Failed(ACKNOWLEDGED.attempt, StackError.Forbidden(null))),
        )

    @Test
    fun answerLost() =
        window(
            name = "List_answer_lost",
            running = ActionState(notice = ActionNotice.Failed(ACKNOWLEDGED.attempt, StackError.AnswerLost)),
        )

    @Test
    fun running() =
        window(
            "List_running",
            ActionState(running = setOf(ActionState.Running(PROFILE.id, ACKNOWLEDGED.attempt.action))),
        )

    @Test
    fun filters() = filters("Filters_phone")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun filtersInDark() = filters("Filters_dark")

    @Test
    @Config(fontScale = 2f)
    fun filtersInLargeFont() = filters("Filters_large_font")

    @Test
    fun swipe() {
        compose.show { Content() }
        compose.onNodeWithText("web-1:9100 does not answer").performTouchInput {
            down(centerLeft)
            moveBy(Offset(x = width * 0.6f, y = 0f))
        }
        compose.windowPicture("List_swipe")
    }

    private fun filters(name: String) {
        val choice = ListChoice().withReceiver("on-call").withMatcher(matcher(name = "instance", pattern = "web-.*"))
        val state = listState(choice = choice)
        picture(name) { FilterForm(state = state as AlertListState.Content, onChoose = {}, onClose = {}) }
    }

    private fun screen(
        name: String,
        state: AlertListState = listState(),
    ) = picture(name) { Content(state) }

    private fun window(
        name: String,
        running: ActionState,
    ) = compose.screenPicture(name) { Content(running = running) }
}

@Composable
private fun Content(
    state: AlertListState = listState(),
    running: ActionState = ActionState(),
) {
    AtTime(NOW) {
        AlertListScreen(
            state = state,
            running = running,
            actions = AlertListActions(),
            zone = ZoneOffset.UTC,
        )
    }
}
