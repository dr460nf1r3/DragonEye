package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AmbientScreenScreenshotTest {
    @get:Rule
    val zone = TimeZoneOfTheImages()

    private val last = SAMPLE_WATCH_ALERTS.reading.last!!

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `counts on a large display`() =
        capture("AmbientScreen_large", mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 12))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `old counts of each severity in German with the largest font`() =
        capture("AmbientScreen_old_german", AlertSeverity.entries.associateWith { 999 }, age = Duration.ofDays(1))

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `no alerts`() = capture("AmbientScreen_empty", counts = emptyMap())

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `no phone in German`() =
        appPicture("AmbientScreen_no_phone_german") {
            AmbientScreen { AlertsState.Shown(PhoneData.Missing, last.readAt, problem = PhoneEnd.NO_PHONE) }
        }

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `counts of two profiles and one without a session in German`() {
        val work = SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("work"), isActive = false)
        val club = work.copy(profile = ProfileId("club"), reading = Reading(problem = ReadProblem.SIGNED_OUT))
        val state = AlertsState.Shown(PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS, work, club)), last.readAt)
        appPicture("AmbientScreen_profiles_german") { AmbientScreen { state } }
    }

    private fun capture(
        name: String,
        counts: Map<AlertSeverity, Int>,
        age: Duration = Duration.ZERO,
    ) {
        val content = WatchContent(counts, details = null)
        val alerts = SAMPLE_WATCH_ALERTS.copy(reading = Reading(last.copy(value = content)))
        val state = AlertsState.Shown(PhoneData.Alerts(listOf(alerts)), now = last.readAt + age)
        appPicture(name) { AmbientScreen { state } }
    }
}
