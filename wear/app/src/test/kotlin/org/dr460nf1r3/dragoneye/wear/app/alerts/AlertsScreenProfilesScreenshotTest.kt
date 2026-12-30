package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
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

private val NOW = SAMPLE_WATCH_ALERTS.reading.last!!.readAt + Duration.ofMinutes(1)
private val DISK = SAMPLE_WATCH_ALERT
private val SWAP =
    DISK.copy(
        fingerprint = Fingerprint("00000000000000a2"),
        name = "SwapFull",
        severity = AlertSeverity.WARNING,
        startedAt = NOW - Duration.ofMinutes(16),
    )
private val BACKUP =
    DISK.copy(
        fingerprint = Fingerprint("00000000000000a3"),
        name = "BackupFailed",
        startedAt = NOW - Duration.ofMinutes(5),
    )
private val CERTIFICATE =
    DISK.copy(
        fingerprint = Fingerprint("00000000000000a4"),
        name = "CertificateExpires",
        severity = AlertSeverity.INFO,
        startedAt = NOW - Duration.ofDays(2),
        isSilenced = true,
    )
private val HOME = itemOf(name = "Home", alerts = listOf(DISK, SWAP, CERTIFICATE))
private val WORK = itemOf(name = "Work", alerts = listOf(BACKUP), age = Duration.ofMinutes(2))
private val QUIET = itemOf(name = "Lab", alerts = emptyList())
private val CLUB =
    itemOf(name = "Club", alerts = emptyList()).copy(reading = Reading(problem = ReadProblem.SIGNED_OUT))
private val LOCKED =
    listOf(HOME, WORK, QUIET).map { item ->
        val last = item.reading.last!!
        val content = last.value.copy(details = null)
        item.copy(name = null, reading = Reading(last.copy(value = content)), isAppLocked = true)
    }

private fun itemOf(
    name: String,
    alerts: List<WatchAlert>,
    age: Duration = Duration.ofMinutes(1),
): WatchAlerts {
    val counts = alerts.filterNot { it.isSilenced }.groupingBy { it.severity }.eachCount()
    val content = WatchContent(counts, WatchContent.Details(alerts, alerts.size))
    val last = SAMPLE_WATCH_ALERTS.reading.last!!
    return SAMPLE_WATCH_ALERTS.copy(
        profile = ProfileId(name.lowercase()),
        name = name,
        isActive = name == "Home",
        reading = Reading(last.copy(value = content, readAt = NOW - age)),
    )
}

/** The list of a phone with several profiles. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertsScreenProfilesScreenshotTest {
    @get:Rule
    val zone = TimeZoneOfTheImages()

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `two profiles on a small display`() = capture("AlertsScreen_profiles_small", HOME, WORK)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `three profiles on a large display`() = capture("AlertsScreen_profiles_large", HOME, WORK, CLUB)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `end of three profiles`() = capture("AlertsScreen_profiles_end", HOME, WORK, CLUB, isAtEnd = true)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `two profiles in German with the largest font`() = capture("AlertsScreen_profiles_german", HOME, WORK)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `end of three profiles in German with the largest font`() =
        capture("AlertsScreen_profiles_end_german", HOME, WORK, CLUB, isAtEnd = true)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `old alerts of a server out of reach, and a profile without an alert`() {
        val old = WORK.copy(reading = WORK.reading.copy(problem = ReadProblem.UNREACHABLE))
        capture("AlertsScreen_profiles_old", old, QUIET)
    }

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `no phone and two profiles`() =
        capture("AlertsScreen_profiles_no_phone", HOME, WORK, problem = PhoneEnd.NO_PHONE)

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `app lock with three profiles`() = capture("AlertsScreen_profiles_locked", *LOCKED.toTypedArray())

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `end with the app lock and three profiles in German`() =
        capture("AlertsScreen_profiles_locked_end_german", *LOCKED.toTypedArray(), isAtEnd = true)

    private fun capture(
        name: String,
        vararg profiles: WatchAlerts,
        isAtEnd: Boolean = false,
        problem: PhoneEnd? = null,
    ) {
        val state = AlertsState.Shown(PhoneData.Alerts(profiles.toList()), NOW, problem = problem)
        appPicture(name, isAtEnd = isAtEnd) { AlertsScreen(state, AlertsReactions()) }
    }
}
