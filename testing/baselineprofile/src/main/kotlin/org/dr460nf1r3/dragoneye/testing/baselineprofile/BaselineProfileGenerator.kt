package org.dr460nf1r3.dragoneye.testing.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.onElement
import androidx.test.uiautomator.scrollToElement
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val FIRST_START_MILLIS = 5_000L

/** Records which code the app uses until its first dashboard. scripts/baseline-profile.sh runs it. */
class BaselineProfileGenerator {
    @get:Rule
    val rule: BaselineProfileRule = BaselineProfileRule()

    /**
     * The app keeps the profile and the login between two tests, so only the first one signs in. It taps the last
     * element with a text, because the title of a screen can have the same text as the button below it.
     */
    @Before
    fun signIn() {
        uiAutomator {
            startApp(app())
            onElementOrNull(FIRST_START_MILLIS) { textAsString() == "Open settings" }?.run {
                click()
                tapLast("Add profile")
                write("Stack", field = "Name")
                swipeTo("User and password")
                write(grafanaUrl(), field = "Grafana URL")
                swipeTo("Trust user certificates")
                swipeTo("Save and sign in")
                write("local", field = "User name")
                write("dragon:eye", field = "Password")
                tapLast("Sign in")
                onElement { textAsString() == "Signed in as Local Editor" }
            }
        }
    }

    @Test
    fun start() {
        rule.collect(app(), includeInStartupProfile = true) { startActivityAndWait() }
    }

    @Test
    fun firstDashboard() {
        rule.collect(app()) {
            startActivityAndWait()
            uiAutomator {
                swipeTo("Node overview")
                onElement { textAsString() == "Uptime" }
                onElement { isScrollable }.fling(Direction.DOWN)
            }
        }
    }

    private fun app() = argument(name = "applicationId", correction = "The build script of this module gives it")

    private fun grafanaUrl() =
        argument(name = "grafanaUrl", correction = "Run scripts/baseline-profile.sh, which gives it")

    private fun argument(
        name: String,
        correction: String,
    ): String = requireNotNull(InstrumentationRegistry.getArguments().getString(name)) { correction }

    private fun UiAutomatorTestScope.tapLast(text: String) {
        onElements { textAsString() == text }.last().click()
    }

    private fun UiAutomatorTestScope.swipeTo(text: String) =
        onElement { isScrollable }.scrollToElement(Direction.DOWN) { textAsString() == text }.click()

    private fun UiAutomatorTestScope.write(
        text: String,
        field: String,
    ) {
        tapLast(field)
        onElement { isFocused && isEditable }.text = text
    }
}
