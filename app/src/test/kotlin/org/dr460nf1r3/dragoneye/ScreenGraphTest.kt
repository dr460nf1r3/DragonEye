package org.dr460nf1r3.dragoneye

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertKey
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.assistant.navigation.InvestigationKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.FullScreenPanelKey
import org.dr460nf1r3.dragoneye.feature.history.navigation.HistoryKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceFormKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceListKey
import org.dr460nf1r3.dragoneye.feature.silences.navigation.SilenceTemplateKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Opens the screens of all features with the real object graph, so each view model is created with its real parts. */
@RunWith(RobolectricTestRunner::class)
class ScreenGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val app by lazy { RealScreens(compose) }

    @Test
    fun `each screen of the dashboards leads to the login of the active profile`() {
        app.addProfile()

        repeat(2) { app.goBack() }
        app.signInFrom("the list of the dashboards")

        app.show(DashboardKey("node"))
        app.signInFrom("a dashboard")

        app.show(FullScreenPanelKey(uid = "node", panel = "1"))
        app.signInFrom("a panel")
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `two dashboards can link to each other`() {
        val stack = listOf(DashboardListKey, DashboardKey("a"), DashboardKey("b"), DashboardKey("a"))
        app.show(*stack.toTypedArray())

        repeat(stack.size - 1) {
            compose.waitForIdle()
            app.goBack()
        }

        app.waitFor(hasText("No profile"), "the way back does not end at the list")
    }

    @Test
    fun `the alerts, the silences and the history open with the real parts`() {
        app.addProfile()
        repeat(2) { app.goBack() }

        compose.onNodeWithText("Alerts").performClick()
        app.waitFor(hasText("No Alertmanager"), "the bar does not open the alerts")

        app.show(AlertKey("1"))
        app.waitFor(hasText("Not found"), "an alert does not open")
        app.show(SilenceListKey)
        app.waitFor(hasText("No Alertmanager"), "the silences do not open")
        app.show(SilenceFormKey(fingerprint = "1"))
        app.waitFor(SIGNED_OUT, "the form of a silence does not open")
        val template = SilenceTemplate(name = "Reboot", matchers = emptyList(), minutes = 30, comment = "")
        app.show(SilenceTemplateKey(template))
        app.waitFor(hasText("Save template"), "the form of a template does not open")
        app.show(HistoryKey())
        app.waitFor(hasText("No relay"), "the history does not open")
    }

    @Test
    fun `the investigation of an alert that is over opens with the real parts`() {
        app.addProfile()

        app.show(InvestigationKey("disk"))

        app.waitFor(hasText("This alert is over"), "an investigation does not open")
    }

    @Test
    @Config(qualifiers = "w900dp-h800dp")
    fun `a screen that opens without its list has a way back in a wide window`() {
        app.addProfile()
        val stacks =
            listOf(HistoryKey() to AlertKey("1"), AlertListKey() to SilenceFormKey(fingerprint = "1"))
        stacks.forEach { (from, to) ->
            app.show(from, to)
            app.waitFor(hasContentDescription("Back"), "$to has no way back")
        }
    }
}
