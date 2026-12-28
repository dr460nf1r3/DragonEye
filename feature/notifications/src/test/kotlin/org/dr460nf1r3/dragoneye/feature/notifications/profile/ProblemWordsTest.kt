package org.dr460nf1r3.dragoneye.feature.notifications.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.feature.notifications.NOW
import org.dr460nf1r3.dragoneye.feature.notifications.NTFY
import org.dr460nf1r3.dragoneye.feature.notifications.overview.NotificationSettingsActions
import org.dr460nf1r3.dragoneye.feature.notifications.settings
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ProblemWordsTest {
    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(settings())
    private val calls = mutableListOf<String>()

    @Test
    fun `each problem says what the user can do`() {
        show()

        PushProblem.entries.forEach { problem ->
            shown = settings(status = PushStatus.Failed(problem, lastRegistration = null))
            val (title, advice) = problem.words()

            compose.onNodeWithText(title).assertIsDisplayed()
            compose.onNodeWithText(advice, substring = true).assertIsDisplayed()
            compose.onNodeWithText("Try again").performClick()
        }

        assertEquals(PushProblem.entries.map { "register" }, calls)
    }

    @Test
    fun `a refused token leads to the profile`() {
        show()
        shown = settings(status = PushStatus.Failed(PushProblem.RELAY_REFUSED, lastRegistration = null))
        compose.onNodeWithText("Open profile").performClick()

        shown = settings(status = PushStatus.NoAlertmanager)
        compose.onNodeWithText("Open profile").performClick()

        assertEquals(listOf("profile", "profile"), calls)
    }

    @Test
    fun `a missing push service depends on the choice and the distributors`() {
        show()
        val missing = settings(status = PushStatus.Failed(PushProblem.NOT_AVAILABLE, lastRegistration = null))

        shown = missing.copy(choice = PushChoice.FCM)
        compose.onNodeWithText("Choose another push service", substring = true).assertIsDisplayed()

        shown = missing.copy(distributors = Distributors(listOf(NTFY), current = null))
        compose.onNodeWithText("Choose a distributor").assertIsDisplayed()
        compose.onNodeWithText("Choose the one below", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Try again").assertDoesNotExist()

        shown = missing.copy(distributors = Distributors(listOf(NTFY), current = NTFY))
        compose.onNodeWithText("was not ready", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the distributor that needs the user has its name`() {
        show()
        shown =
            settings(status = PushStatus.Failed(PushProblem.ACTION_REQUIRED, lastRegistration = NOW))
                .copy(distributors = Distributors(listOf(NTFY), current = NTFY))

        compose.onNodeWithText("Open ntfy", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Last registration: Dec 27, 2026", substring = true).assertIsDisplayed()
    }

    @Test
    fun `a registration names its push service and its time`() {
        show()
        shown = settings(status = PushStatus.Registered(PushWay.FCM, NOW))

        compose.onNodeWithText("Messages come through Firebase Cloud Messaging.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Last registration: Dec 27, 2026", substring = true).assertIsDisplayed()
    }

    @Test
    fun `too many devices has the words of the relay and the limit`() {
        show()
        val status = PushStatus.Failed(PushProblem.TOO_MANY_DEVICES, lastRegistration = null, refusal = "No place")
        shown = settings(status).copy(account = SAMPLE_ACCOUNT.copy(maxDevices = 3))

        compose.onNodeWithText("No place. You can have 3 devices.", substring = true).assertIsDisplayed()
    }

    private fun PushProblem.words(): Pair<String, String> =
        when (this) {
            PushProblem.NOT_AVAILABLE -> "No push service" to "Install an app"
            PushProblem.RELAY_UNREACHABLE -> "Relay not reachable" to "Check the network connection"
            PushProblem.RELAY_REFUSED -> "Relay refused the phone" to "Enter your token"
            PushProblem.TOO_MANY_DEVICES -> "Too many devices" to "ask the operator"
            PushProblem.RELAY_BUSY -> "Relay not ready" to "tries it again"
            PushProblem.SERVICE_FAILED -> "Registration failed" to "could not register the app"
            PushProblem.ACTION_REQUIRED -> "Distributor needs you" to "Open the distributor"
            PushProblem.UNREGISTERED -> "Registration ended" to "Try again to register it"
        }

    private fun show() {
        val actions =
            NotificationSettingsActions(
                onRegisterAgain = { calls += "register" },
                onEditProfile = { calls += "profile" },
            )
        compose.setContent { Themed { StatusCard(settings = shown, zone = ZoneOffset.UTC, actions = actions) } }
    }
}
