package org.dr460nf1r3.dragoneye

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertListKey
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardListKey
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG = "Monitoring of the second data centre"

/** The list of `feature:dashboards` with the button of `feature:settings`. Only the app has both. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileSelectorScreenshotTest : LocalGrafanaRules() {
    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun open() {
        signInToTwoAndShow("Homelab", "Work", "Club")

        compose.onNode(hasText("Homelab") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

        compose.windowPicture("ProfileSelector_open")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun openInTheAlerts() {
        val names = listOf("Homelab", "Work", "Club")
        val down = LocalAlert(name = "InstanceDown", summary = "web-1:9100 does not answer")
        val profiles = names.map { grafana.profileWith(it, listOf(down)) }
        app.save(*profiles.toTypedArray())
        profiles.take(2).forEach(app::signIn)
        app.show(AlertListKey())
        chooseIn(button = "Homelab", entry = "All profiles")
        app.waitFor(hasText("3 profiles"), "the list does not show all profiles")
        app.waitFor(hasText("Signed out"), "the list does not say that a profile is signed out")

        compose.onNode(hasText("All") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

        compose.windowPicture("ProfileSelector_alerts")
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-night-xhdpi")
    fun longNameDark() {
        signInToTwoAndShow(LONG, "Work")

        compose.windowPicture("ProfileSelector_long_name_dark")
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-notnight-xhdpi", fontScale = 2f)
    fun longNameLargeFont() {
        signInToTwoAndShow(LONG, "Work")

        compose.onNodeWithContentDescription("Settings").assertIsDisplayed()
        compose.windowPicture("ProfileSelector_long_name_large_font")
    }

    private fun chooseIn(
        button: String,
        entry: String,
    ) {
        app.waitFor(hasText(button) and hasClickAction(), "there is no button with $button")
        listOf(button, entry).forEach {
            compose.onNode(hasText(it) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        }
    }

    private fun signInToTwoAndShow(vararg names: String) {
        val profiles = names.map(grafana::profile)
        app.save(*profiles.toTypedArray())
        profiles.take(2).forEach(app::signIn)
        app.show(DashboardListKey)
        app.waitFor(hasText("Not now"), "the app does not ask about updates")
        compose.press("Not now")
        compose.waitFor("the app does not close the question about updates") {
            compose.onAllNodesWithText("Not now").fetchSemanticsNodes().isEmpty()
        }
        app.waitFor(hasText("Node overview"), "the list does not load")
    }
}
