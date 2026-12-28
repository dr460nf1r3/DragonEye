package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.TimeZoneOfTheImages
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.wear.app.LARGEST
import org.dr460nf1r3.dragoneye.wear.app.action.PhoneEnd
import org.dr460nf1r3.dragoneye.wear.app.appPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val LAST = SAMPLE_WATCH_ALERTS.reading.last!!
private val WARNING =
    SAMPLE_WATCH_ALERT.copy(
        fingerprint = Fingerprint("00000000000000a2"),
        name = "KubePersistentVolumeFillingUp",
        severity = AlertSeverity.WARNING,
        startedAt = SAMPLE_WATCH_ALERT.startedAt - Duration.ofDays(3),
    )
private val SILENCED =
    SAMPLE_WATCH_ALERT.copy(
        fingerprint = Fingerprint("00000000000000a3"),
        name = null,
        severity = AlertSeverity.INFO,
        isSilenced = true,
    )
private val COUNTS =
    mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 12, AlertSeverity.OTHER to 1)
private val LIST = WatchContent.Details(listOf(SAMPLE_WATCH_ALERT, WARNING, SILENCED), total = 73)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertsScreenScreenshotTest {
    @get:Rule
    val zone = TimeZoneOfTheImages()

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `alerts on a small display`() = capture("AlertsScreen_small", stateOf(WatchContent(COUNTS, LIST)))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `alerts on a large display`() = capture("AlertsScreen_large", stateOf(WatchContent(COUNTS, LIST)))

    @Test
    @Config(qualifiers = WATCH_SMALL, fontScale = LARGEST)
    fun `alerts with the largest font`() = capture("AlertsScreen_largest_font", stateOf(WatchContent(COUNTS, LIST)))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL)
    fun `alerts in German`() = capture("AlertsScreen_german", stateOf(WatchContent(COUNTS, LIST)))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `end of the alerts`() = capture("AlertsScreen_end", stateOf(WatchContent(COUNTS, LIST)), isAtEnd = true)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `end of the alerts in German`() =
        capture("AlertsScreen_end_german", stateOf(WatchContent(COUNTS, LIST)), isAtEnd = true)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `end with the app lock`() =
        capture("AlertsScreen_locked_end", stateOf(WatchContent(COUNTS, details = null)), isAtEnd = true)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `silenced alerts of two profiles`() {
        val silenced = WatchContent(counts = emptyMap(), WatchContent.Details(listOf(SILENCED), total = 1))
        val state = stateOf(silenced)
        val work = state.alerts.copy(profile = ProfileId("work"), name = "Work")
        capture("AlertsScreen_silenced", state.copy(profiles = listOf(state.alerts, work)))
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `old alerts and the reason`() {
        val state = stateOf(WatchContent(COUNTS, LIST), age = Duration.ofDays(1))
        capture("AlertsScreen_old", state.copy(problem = PhoneEnd.NO_PHONE))
    }

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `old alerts in German with the largest font`() {
        val state = stateOf(WatchContent(COUNTS, LIST), age = Duration.ofDays(1))
        capture("AlertsScreen_old_german", state.copy(problem = PhoneEnd.NOT_REFRESHED))
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `no alerts`() = capture("AlertsScreen_empty", stateOf(EMPTY))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `no alerts while the watch asks`() =
        capture("AlertsScreen_refreshing", stateOf(EMPTY).copy(isRefreshing = true))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `app lock`() = capture("AlertsScreen_locked", stateOf(WatchContent(COUNTS, details = null)))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `app lock in German`() = capture("AlertsScreen_locked_german", stateOf(WatchContent(COUNTS, details = null)))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL)
    fun `names that the phone did not send in German`() {
        val state = stateOf(WatchContent(COUNTS, details = null))
        val old = state.copy(alerts = state.alerts.copy(isAppLocked = null))
        capture("AlertsScreen_names_missing_german", old, isAtEnd = true)
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `signed out`() {
        val alerts = SAMPLE_WATCH_ALERTS.copy(reading = Reading(problem = ReadProblem.SIGNED_OUT))
        capture("AlertsScreen_signed_out", AlertsState.Shown(alerts, listOf(alerts), now = LAST.readAt))
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `never read`() {
        val alerts = SAMPLE_WATCH_ALERTS.copy(reading = Reading())
        capture("AlertsScreen_never_read", AlertsState.Shown(alerts, listOf(alerts), now = LAST.readAt))
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `nothing from the phone`() = capture("AlertsScreen_missing", AlertsState.Missing())

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `nothing from the phone in German`() = capture("AlertsScreen_missing_german", AlertsState.Missing())

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `first request`() = capture("AlertsScreen_first_request", AlertsState.Missing(isRefreshing = true))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `failed first request in German`() =
        capture("AlertsScreen_first_failure_german", AlertsState.Missing(problem = PhoneEnd.NO_PHONE))

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `old app on the watch`() = capture("AlertsScreen_update_watch", AlertsState.UpdateWatch)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `old app on the phone`() = capture("AlertsScreen_update_phone", AlertsState.UpdatePhone)

    private fun capture(
        name: String,
        state: AlertsState,
        isAtEnd: Boolean = false,
    ) = appPicture(name, isAtEnd = isAtEnd) { AlertsScreen(state, AlertsReactions()) }

    private fun stateOf(
        content: WatchContent,
        age: Duration = Duration.ZERO,
    ): AlertsState.Shown {
        val isLocked = content.details == null
        val alerts = SAMPLE_WATCH_ALERTS.copy(reading = Reading(LAST.copy(value = content)), isAppLocked = isLocked)
        return AlertsState.Shown(alerts, listOf(alerts), now = LAST.readAt + age)
    }

    private companion object {
        val EMPTY = WatchContent(counts = emptyMap(), WatchContent.Details(alerts = emptyList(), total = 0))
    }
}
