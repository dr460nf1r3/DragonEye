package org.dr460nf1r3.dragoneye.wear.app

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.wear.compose.foundation.LocalAmbientModeManager
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.PhoneReply
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchAnswer
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.core.wear.WatchLock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.FeltHaptics
import org.dr460nf1r3.dragoneye.wear.app.action.ActionViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsViewModel
import org.dr460nf1r3.dragoneye.wear.app.place.PlacesViewModel
import org.junit.Before
import org.junit.Rule
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** What a user does with the app and sees there, with a phone that the test answers for. */
@OptIn(ExperimentalTestApi::class)
open class WatchAppUser {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    protected val phone = FakePhoneLink()
    protected val clock = FakeClock(SAMPLE_WATCH_ALERTS.reading.last!!.readAt)

    internal val ambient = FakeAmbient()
    protected val haptics = FeltHaptics()

    @Before
    fun openApp() {
        phone.data.value = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS))
        val places = PlacesViewModel()
        val alerts = AlertsViewModel(phone, clock)
        val action = ActionViewModel(phone, { WatchLock.UNLOCKED }, clock)
        compose.setContent {
            CompositionLocalProvider(
                LocalAmbientModeManager provides ambient,
                LocalHapticFeedback provides haptics,
            ) { WatchApp(places, alerts, action) }
        }
    }

    protected fun tap(text: String) {
        shows(text)
        compose.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    protected fun hides(text: String) {
        compose.waitForIdle()
        compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).assertCountEquals(0)
    }

    protected fun goBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    // The view models wait on the main thread, whose clock is not the one of Compose.
    protected fun pass(time: Duration) {
        shadowOf(Looper.getMainLooper()).idleFor(time)
        compose.waitForIdle()
    }

    protected fun shows(text: String) {
        compose.waitForIdle()
        val matching = hasText(text)
        if (compose.onAllNodes(matching).fetchSemanticsNodes().isEmpty()) {
            compose.onNode(hasScrollAction()).performScrollToNode(matching)
        }
        compose.onNode(matching).assertExists()
    }

    protected fun announces(text: String) {
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        compose.onNode(hasText(text, substring = true) and polite).assertExists()
    }

    protected fun show(alerts: WatchAlerts) {
        show(PhoneData.Alerts(listOf(alerts)))
    }

    protected fun show(data: PhoneData) {
        phone.data.value = data
        compose.waitForIdle()
    }

    protected fun answer(answer: WatchAnswer) {
        reply(PhoneReply.Answered(answer))
    }

    protected fun answerRefreshed(seconds: Long) {
        val read = SAMPLE_WATCH_ALERTS.readLater(seconds).reading.last!!
        answer(WatchAnswer.Refreshed(read.readAt))
    }

    protected fun reply(reply: PhoneReply) {
        phone.answerTo(phone.requests.lastIndex).complete(reply)
        compose.waitForIdle()
    }

    protected fun WatchAlerts.readLater(seconds: Long): WatchAlerts {
        val last = reading.last!!
        return copy(reading = reading.copy(last = last.copy(readAt = last.readAt.plusSeconds(seconds))))
    }

    // Null for no names.
    protected fun WatchAlerts.with(alerts: List<WatchAlert>?): WatchAlerts {
        val last = reading.last!!
        val details = alerts?.let { WatchContent.Details(it, total = it.size) }
        return copy(reading = reading.copy(last = last.copy(value = last.value.copy(details = details))))
    }
}
