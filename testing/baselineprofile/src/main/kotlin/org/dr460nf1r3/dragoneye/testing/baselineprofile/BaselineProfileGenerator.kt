package org.dr460nf1r3.dragoneye.testing.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.scrollToElement
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val FIRST_START_MILLIS = 5_000L
private const val SCREEN_CHANGE_MILLIS = 2_000L

/** Records which code the app uses until its first dashboard. scripts/baseline-profile.sh runs it. */
class BaselineProfileGenerator {
    @get:Rule
    val rule: BaselineProfileRule = BaselineProfileRule()

    /**
     * The app keeps the profile and the login between two tests, so only the first one signs in. The tags are in
     * SetupTags.kt, and ScriptedSetupTest does these steps without a device. The last text is English, so the
     * language of the app is too.
     */
    @Before
    fun signIn() {
        uiAutomator {
            device.executeShellCommand("cmd locale set-app-locales ${app()} --user 0 --locales en-US")
            startApp(app())
            val welcome = onElementOrNull(FIRST_START_MILLIS) { viewIdResourceName == "welcome_start" }
            if (welcome != null) addProfile()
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
                onElement { isScrollable }
                    .scrollToElement(Direction.DOWN) { textAsString() == "Node overview" }
                    .click()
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

    private fun UiAutomatorTestScope.addProfile() {
        tapTag("welcome_start")
        tapTag("updates_decline")
        writeTag("profile_name", text = "Stack")
        tapTag("profile_password_login")
        writeTag("profile_grafana_url", text = grafanaUrl())
        tapTag("profile_user_certificates")
        tapTag("profile_save")
        writeTag("login_user_name", text = "local")
        writeTag("login_password", text = "dragon:eye")
        tapTag("login_submit")
        onElement { textAsString() == "Signed in as Local Editor" }
    }

    private fun UiAutomatorTestScope.tapTag(tag: String) {
        val visible = onElementOrNull(SCREEN_CHANGE_MILLIS) { viewIdResourceName == tag }
        val element =
            visible ?: onElement { isScrollable }.scrollToElement(Direction.DOWN) { viewIdResourceName == tag }
        element.click()
    }

    private fun UiAutomatorTestScope.writeTag(
        tag: String,
        text: String,
    ) {
        tapTag(tag)
        onElement { isFocused && isEditable }.text = text
    }
}
