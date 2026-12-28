package org.dr460nf1r3.dragoneye.feature.notifications.overview

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.QuietHours
import org.dr460nf1r3.dragoneye.core.notify.SeverityRule
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.notifications.NTFY
import org.dr460nf1r3.dragoneye.feature.notifications.POLLED
import org.dr460nf1r3.dragoneye.feature.notifications.PUSHED
import org.dr460nf1r3.dragoneye.feature.notifications.SUNUP
import org.dr460nf1r3.dragoneye.feature.notifications.SettingsEnvironment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalTime

private const val PERMISSION = Manifest.permission.POST_NOTIFICATIONS

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class NotificationsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var environment = SettingsEnvironment()
    private var profilePages = 0
    private val screen = ScreenLifecycle()
    private val rules get() = environment.store.rules.value

    @Test
    fun `the user chooses the push service and the distributor`() {
        show()
        text("Automatic").assertIsSelected()
        text("UnifiedPush").performClick()
        text("Sunup").performClick()
        compose.waitForIdle()

        text("Sunup").assertIsSelected()
        assertEquals(PushChoice.UNIFIED_PUSH, stored().choice)
        assertEquals(SUNUP, runBlocking { environment.distributors.current() })
        assertEquals(2, environment.changes)

        text("Firebase Cloud Messaging").performClick()
        compose.onNodeWithText("Sunup").assertDoesNotExist()
    }

    @Test
    fun `a full disk keeps the old choice and says why`() {
        show()
        environment.store.error = StackError.StorageFailed

        text("UnifiedPush").performClick()
        compose.waitForIdle()

        text("Automatic").assertIsSelected()
        compose.onNodeWithText("Not saved.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the only distributor gets the registration after the user chooses it`() {
        environment = SettingsEnvironment(installed = listOf(NTFY))
        show()
        text("ntfy").assertIsNotSelected()
        assertEquals(0, environment.changes)

        text("ntfy").performClick()
        compose.waitForIdle()

        text("ntfy").assertIsSelected()
        assertEquals(1, environment.changes)
        compose.onNodeWithText("Every 15 minutes").assertDoesNotExist()
    }

    @Test
    fun `a profile without a relay has a period and no push service`() {
        environment = SettingsEnvironment(POLLED)
        show()
        compose.onNodeWithText("Firebase Cloud Messaging").assertDoesNotExist()
        compose.onNodeWithText("Distributor for all profiles").assertDoesNotExist()
        text("Every 15 minutes").assertIsSelected()
        text("Every 60 minutes").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Checked every 60 minutes").performScrollTo().assertIsDisplayed()

        text("Off").performClick()
        compose.waitForIdle()

        assertEquals(PushChoice.OFF, stored().choice)
        text("Off").assertIsSelected()
        compose.onNodeWithText("Receivers").assertDoesNotExist()

        text("Every 15 minutes").performClick()
        compose.waitForIdle()
        assertEquals(PushChoice.AUTOMATIC to 15, stored().run { choice to pollingMinutes })
    }

    @Test
    fun `a receiver that Alertmanager lost can still go away`() {
        runBlocking { environment.store.updateState(PUSHED.id) { it.copy(receivers = setOf("old")) } }
        show()
        text("All receivers").assertIsOff()
        text("default").assertIsOff().performClick()
        compose.onNodeWithText("Not in Alertmanager any longer").assertExists()
        text("old").assertIsOn().performClick()
        compose.waitForIdle()

        assertEquals(setOf("default"), stored().receivers)
        compose.onNodeWithText("old").assertDoesNotExist()

        text("All receivers").performClick()
        compose.waitForIdle()
        text("All receivers").assertIsOn()
        assertEquals(emptySet<String>(), stored().receivers)
    }

    @Test
    fun `receivers that do not load say why`() {
        environment = SettingsEnvironment(POLLED)
        environment.alerts.error = StackError.Unreachable
        show()
        text("Server not reachable").assertIsDisplayed()

        environment.alerts.error = null
        text("Try again").performClick()
        compose.waitForIdle()

        text("default").assertIsDisplayed()
    }

    @Test
    fun `a signed out profile leads to its page`() {
        environment.alerts.error = StackError.SignedOut
        show()
        text("Sign in").performClick()

        assertEquals(1, profilePages)
    }

    @Test
    fun `a severity has a rule for the quiet hours and one for the rest`() {
        show()
        text("Warning").performClick()
        inDialog("Silent", index = 0).performScrollTo().performClick()
        inDialog("Not shown", index = 1).performScrollTo().performClick()
        compose.onNodeWithContentDescription("Close sheet").performTouchInput { click(topCenter) }
        compose.waitForIdle()

        assertEquals(
            mapOf(AlertSeverity.WARNING to SeverityRule(usual = Delivery.SILENT, quiet = Delivery.NONE)),
            rules.severities,
        )
        text("Silent, in the quiet hours: Not shown").assertIsDisplayed()
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `the quiet hours have a time and days`() {
        show()
        compose.onNodeWithText("Start").assertDoesNotExist()
        text("Use quiet hours").assertIsOff().performClick()
        compose.waitForIdle()
        assertEquals(QuietHours(start = LocalTime.of(22, 0), end = LocalTime.of(7, 0)), rules.quietHours)
        compose.onNodeWithText("On the next day").assertExists()

        text("Start").performClick()
        compose.onNodeWithContentDescription("1 o'clock").performClick()
        compose.onNodeWithText("OK").performClick()
        compose.waitForIdle()
        assertEquals(LocalTime.of(13, 0), rules.quietHours?.start)

        day("Monday").assertIsOn().performClick()
        compose.waitForIdle()
        day("Monday").assertIsOff()
        assertEquals(DayOfWeek.entries.toSet() - DayOfWeek.MONDAY, rules.quietHours?.days)

        text("Use quiet hours").performClick()
        compose.waitForIdle()
        assertNull(rules.quietHours)
    }

    @Test
    fun `quiet hours without a day say that they never start`() {
        environment.store.rules.value =
            rules.copy(
                quietHours =
                    QuietHours(
                        start = LocalTime.of(1, 0),
                        end = LocalTime.of(6, 0),
                        days = setOf(DayOfWeek.FRIDAY),
                    ),
            )
        show()
        compose.onNodeWithText("On the next day").assertDoesNotExist()
        day("Friday").performClick()
        compose.waitForIdle()

        text("Without a day the quiet hours never start").assertIsDisplayed()
    }

    @Test
    fun `the actions on the lock screen are off while the app lock is on`() {
        environment.store.rules.value = rules.copy(areLockScreenActionsEnabled = true)
        environment.appLock.enabled.value = true
        show()
        text("Actions without unlock").assertIsNotEnabled().assertIsOff()
        text("Not possible while the app lock is on").assertIsDisplayed()

        environment.appLock.enabled.value = false
        compose.waitForIdle()
        text("Actions without unlock").assertIsEnabled().assertIsOn().performClick()
        compose.waitForIdle()

        assertEquals(false, rules.areLockScreenActionsEnabled)
    }

    @Test
    fun `the app asks for the permission only after a press`() {
        show(isPermitted = false)
        assertNull(shadowOf(compose.activity).lastRequestedPermission)

        text("Allow notifications").performClick()
        answer(PackageManager.PERMISSION_GRANTED)

        compose.onNodeWithText("Notifications are blocked").assertDoesNotExist()
    }

    @Test
    fun `only the second refusal leads to the system settings`() {
        show(isPermitted = false)
        canAskAgain(true)
        text("Allow notifications").performClick()
        answer(PackageManager.PERMISSION_DENIED)
        canAskAgain(false)
        text("Allow notifications").performClick()
        answer(PackageManager.PERMISSION_DENIED)
        assertEquals(emptyList<String?>(), openedSettings())

        text("Open system settings").performClick()

        assertEquals(listOf(compose.activity.packageName), openedSettings())
    }

    @Test
    fun `a permission from the system settings counts when the user comes back`() {
        show(isPermitted = false)
        text("Notifications are blocked").assertIsDisplayed()
        permit()
        compose.runOnUiThread {
            screen.lifecycle.currentState = Lifecycle.State.STARTED
            screen.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        compose.waitForIdle()

        compose.onNodeWithText("Notifications are blocked").assertDoesNotExist()
    }

    @Test
    fun `an app without a profile still has the rules`() {
        environment = SettingsEnvironment(profiles = emptyArray())
        show()

        text("There is no profile yet", isPart = true).assertIsDisplayed()
        text("Critical").assertIsDisplayed()
        compose.onAllNodesWithText("Receivers").assertCountEquals(0)
    }

    private fun show(isPermitted: Boolean = true) {
        if (isPermitted) permit()
        val viewModel = environment.open()
        compose.runOnUiThread { screen.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screen) {
                DragonEyeTheme(isMotionRemoved = true) {
                    NotificationSettingsRoute(onBack = {}, onEditProfile = { profilePages += 1 }, viewModel = viewModel)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun permit() = shadowOf(compose.activity.application).grantPermissions(PERMISSION)

    private fun canAskAgain(value: Boolean) =
        shadowOf(compose.activity.packageManager).setShouldShowRequestPermissionRationale(PERMISSION, value)

    // The question for a permission is also an activity, so it does not count.
    private fun openedSettings(): List<String?> =
        generateSequence { shadowOf(compose.activity).nextStartedActivity }
            .filter { it.action == Settings.ACTION_APP_NOTIFICATION_SETTINGS }
            .map { it.getStringExtra(Settings.EXTRA_APP_PACKAGE) }
            .toList()

    // Answers in place of the dialog of Android.
    private fun answer(result: Int) {
        val request = shadowOf(compose.activity).lastRequestedPermission
        assertEquals(listOf(PERMISSION), request.requestedPermissions.toList())
        compose.runOnUiThread {
            val data =
                Intent()
                    .putExtra(RequestMultiplePermissions.EXTRA_PERMISSIONS, request.requestedPermissions)
                    .putExtra(RequestMultiplePermissions.EXTRA_PERMISSION_GRANT_RESULTS, intArrayOf(result))
            compose.activity.activityResultRegistry.dispatchResult(
                requestCode = request.requestCode,
                resultCode = Activity.RESULT_OK,
                data = data,
            )
        }
        compose.waitForIdle()
    }

    private fun stored(): ProfileNotifications =
        runBlocking {
            val profile = checkNotNull(environment.profiles.active.first())
            environment.store.state(profile.id).first()
        }

    private fun text(
        text: String,
        isPart: Boolean = false,
    ): SemanticsNodeInteraction = compose.onNodeWithText(text, substring = isPart).performScrollTo()

    private fun inDialog(
        text: String,
        index: Int,
    ) = compose.onAllNodes(hasText(text) and hasAnyAncestor(isDialog()))[index]

    private fun day(name: String): SemanticsNodeInteraction {
        val checkbox = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)
        return compose.onNode(hasContentDescription(name) and checkbox).performScrollTo()
    }
}
