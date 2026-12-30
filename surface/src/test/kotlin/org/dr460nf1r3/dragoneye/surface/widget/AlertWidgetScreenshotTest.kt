package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

internal val FIRING =
    AlertCounts(
        mapOf(
            AlertSeverity.CRITICAL to 2,
            AlertSeverity.WARNING to 5,
            AlertSeverity.INFO to 12,
            AlertSeverity.OTHER to 1,
        ),
    )
internal val CALM = AlertCounts(emptyMap())
internal val MANY = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1234, AlertSeverity.WARNING to 5678))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class AlertWidgetScreenshotTest {
    @Test
    fun card() = alertPicture("Alerts_card", readBefore(FIRING))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun large() = alertPicture("Alerts_large", readBefore(FIRING), LARGE)

    @Test
    fun row() = alertPicture("Alerts_row", readBefore(FIRING), ROW)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = alertPicture("Alerts_dark", readBefore(FIRING))

    @Test
    fun calm() = alertPicture("Alerts_calm", readBefore(CALM))

    @Test
    fun warning() = alertPicture("Alerts_warning", readBefore(AlertCounts(mapOf(AlertSeverity.WARNING to 3))))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun stale() = alertPicture("Alerts_stale", readBefore(CALM, Duration.ofHours(1)))

    @Test
    fun staleRow() = alertPicture("Alerts_staleRow", readBefore(FIRING, Duration.ofHours(1)), ROW)

    @Test
    fun unreachable() =
        alertPicture("Alerts_unreachable", readBefore(FIRING).copy(problem = ReadProblem.UNREACHABLE), LARGE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = alertPicture("Alerts_german", readBefore(FIRING).copy(problem = ReadProblem.UNREACHABLE), LARGE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanRow() = alertPicture("Alerts_german_row", readBefore(FIRING), ROW)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanCard() {
        val reading = readBefore(FIRING, LONG_AGO).copy(problem = ReadProblem.UNREACHABLE)
        alertPicture("Alerts_german_card", reading)
    }

    @Test
    fun nothing() = alertPicture("Alerts_nothing", Reading(last = null, problem = ReadProblem.SIGNED_OUT))
}
