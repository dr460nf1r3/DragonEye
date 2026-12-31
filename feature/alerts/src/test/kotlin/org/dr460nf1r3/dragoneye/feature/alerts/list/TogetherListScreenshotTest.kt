package org.dr460nf1r3.dragoneye.feature.alerts.list

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.layout.BarMenu
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.feature.alerts.CLUB
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.PROFILE
import org.dr460nf1r3.dragoneye.feature.alerts.WORK
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.alert
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.feed.ListFeed
import org.dr460nf1r3.dragoneye.feature.alerts.keptAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.loaded
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

private val AT_HOME =
    listOf(
        alert(instance = "web-1:9100"),
        alert(
            name = "CertificateExpires",
            instance = "proxy",
            severity = "info",
            summary = "12 days left",
            minutes = 120,
        ),
    )
private val AT_WORK =
    listOf(
        alert(instance = "api-3:9100", minutes = 4),
        alert(
            name = "QueueIsLong",
            instance = "mail-1",
            severity = "warning",
            summary = "840 mails wait",
            minutes = 25,
        ),
    )
private val SIGNED_OUT = AlertFeed.State.Failed(StackError.SignedOut)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TogetherListScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val all = listOf(PROFILE.with(AT_HOME), WORK.with(AT_WORK), CLUB.with(SIGNED_OUT))

    @Test
    fun light() = screen("Together_phone", all)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Together_dark", all)

    @Test
    @Config(qualifiers = GERMAN + "w360dp-h1600dp-night-xhdpi", fontScale = 2f)
    fun largeFontInGerman() = screen("Together_large_font_german_dark", all)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun problems() =
        screen(
            "Together_problems_dark",
            listOf(
                PROFILE.with(keptAlerts(AT_HOME.take(1)).copy(problem = StackError.Unreachable)),
                WORK.with(AlertFeed.State.Failed(StackError.Unreachable)),
                CLUB.with(AlertFeed.State.NoAlertmanager),
            ),
        )

    @Test
    fun withoutAlerts() = screen("Together_empty", listOf(PROFILE.with(emptyList()), WORK.with(emptyList())))

    private fun screen(
        name: String,
        parts: List<ListFeed.ProfileState>,
    ) = picture(name) {
        AtTime(NOW) {
            AlertListScreen(
                state = ListFeed.State.Together(parts).toListState(ListChoice()),
                running = ActionState(),
                actions = AlertListActions(),
                menu = BarMenu(text = "All", clickLabel = "Switch profile", menu = Menu()),
                zone = ZoneOffset.UTC,
            )
        }
    }
}

private fun Profile.with(alerts: List<Alert>) = with(loaded(alerts).copy(profile = this))

private fun Profile.with(state: AlertFeed.State) = ListFeed.ProfileState(this, state)
