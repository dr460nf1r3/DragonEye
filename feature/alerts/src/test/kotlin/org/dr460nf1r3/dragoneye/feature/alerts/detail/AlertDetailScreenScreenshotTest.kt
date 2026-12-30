package org.dr460nf1r3.dragoneye.feature.alerts.detail

import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.alerts.ALERTS
import org.dr460nf1r3.dragoneye.feature.alerts.NOW
import org.dr460nf1r3.dragoneye.feature.alerts.action.ActionState
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import org.dr460nf1r3.dragoneye.feature.alerts.keptAlerts
import org.dr460nf1r3.dragoneye.feature.alerts.loaded
import org.dr460nf1r3.dragoneye.feature.alerts.navigation.AlertLinks
import org.dr460nf1r3.dragoneye.feature.alerts.occurrence
import org.dr460nf1r3.dragoneye.feature.alerts.silence
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.ZoneOffset

private val TWO_DAYS_AGO = NOW - Duration.ofDays(2)
private val OCCURRENCES =
    Occurrences.Found(
        listOf(
            occurrence(startedAt = TWO_DAYS_AGO, resolvedAt = TWO_DAYS_AGO + Duration.ofMinutes(134)),
            occurrence(startedAt = TWO_DAYS_AGO - Duration.ofDays(3), resolvedAt = null),
        ),
    )
private val FIRING =
    ALERTS[0].copy(
        annotations =
            ALERTS[0].annotations +
                mapOf(
                    "description" to "The scrape of web-1:9100 fails for more than 5 minutes.",
                    "runbook_url" to "https://wiki.example.org/instance-down",
                ),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class AlertDetailScreenScreenshotTest {
    @Test
    fun phone() = screen("Detail_phone", content())

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = screen("Detail_dark", content())

    @Test
    @Config(qualifiers = "w400dp-h1900dp-xhdpi", fontScale = 2f)
    fun largeFont() = screen("Detail_large_font", content(ALERTS[1]))

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("Detail_wide", content())

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = screen("Detail_german", content())

    @Test
    fun acknowledged() = screen("Detail_acknowledged", content(ALERTS[1]))

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun acknowledgedInDark() = screen("Detail_acknowledged_dark", content(ALERTS[1]))

    @Test
    fun ended() = screen("Detail_ended", content(alert = null))

    @Test
    fun kept() = screen("Detail_kept", content(loaded = keptAlerts()))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun keptInGerman() = screen("Detail_kept_german_dark", content(ALERTS[1], keptAlerts()))

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun endedInKeptList() = screen("Detail_kept_ended_german", content(alert = null, loaded = keptAlerts()))

    @Test
    fun error() = screen("Detail_error", AlertDetailState.Failed(StackError.Unreachable))

    private fun content(
        alert: Alert? = FIRING,
        loaded: AlertFeed.State.Loaded = loaded(),
    ) = AlertDetailState.Content(
        fingerprint = FIRING.fingerprint,
        loaded = loaded,
        alert = alert,
        silences = if (alert?.state == AlertState.SILENCED) listOf(silence()) else emptyList(),
        occurrences = OCCURRENCES,
    )

    private fun screen(
        name: String,
        state: AlertDetailState,
    ) = picture(name) {
        AtTime(NOW) {
            AlertDetailScreen(
                state = state,
                running = ActionState(),
                onBack = {},
                links = AlertLinks(),
                onRefresh = {},
                onEvent = {},
                zone = ZoneOffset.UTC,
            )
        }
    }
}
