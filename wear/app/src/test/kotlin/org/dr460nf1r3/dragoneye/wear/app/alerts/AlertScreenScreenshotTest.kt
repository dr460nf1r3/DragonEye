package org.dr460nf1r3.dragoneye.wear.app.alerts

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.TimeZoneOfTheImages
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_SMALL
import org.dr460nf1r3.dragoneye.wear.app.LARGEST
import org.dr460nf1r3.dragoneye.wear.app.appPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val NOW = SAMPLE_WATCH_ALERTS.reading.last!!.readAt
private val HOME = AlertsState.Shown(SAMPLE_WATCH_ALERTS, listOf(SAMPLE_WATCH_ALERTS), NOW)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlertScreenScreenshotTest {
    @get:Rule
    val zone = TimeZoneOfTheImages()

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `small display`() = capture("AlertScreen_small")

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `large display`() = capture("AlertScreen_large")

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `German with the largest font`() = capture("AlertScreen_german")

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `the actions`() = capture("AlertScreen_end", isAtEnd = true)

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `the actions in German with the largest font`() = capture("AlertScreen_end_german", isAtEnd = true)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun silenced() = capture("AlertScreen_silenced", SAMPLE_WATCH_ALERT.copy(isSilenced = true))

    @Test
    @Config(qualifiers = WATCH_LARGE)
    fun `last action without a result`() = capture("AlertScreen_unsure", isUnsure = true)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `alert that is over`() = capture("AlertScreen_gone", alert = null)

    @Test
    @Config(qualifiers = WATCH_SMALL)
    fun `two profiles`() = captureProfiles("ProfilesScreen", names = listOf("Home", "Work"))

    @Test
    @Config(qualifiers = GERMAN + WATCH_SMALL, fontScale = LARGEST)
    fun `two profiles with the app lock`() = captureProfiles("ProfilesScreen_locked", names = listOf(null, null))

    private fun capture(
        name: String,
        alert: WatchAlert? = SAMPLE_WATCH_ALERT,
        isUnsure: Boolean = false,
        isAtEnd: Boolean = false,
    ) = appPicture(name, isAtEnd = isAtEnd) {
        AlertScreen(state = HOME, alert = alert, isUnsure = isUnsure, reactions = AlertsReactions())
    }

    private fun captureProfiles(
        name: String,
        names: List<String?>,
    ) {
        val profiles =
            names.mapIndexed { i, title -> SAMPLE_WATCH_ALERTS.copy(profile = ProfileId("p$i"), name = title) }
        appPicture(name) { ProfilesScreen(AlertsState.Shown(profiles.first(), profiles, NOW)) {} }
    }
}
