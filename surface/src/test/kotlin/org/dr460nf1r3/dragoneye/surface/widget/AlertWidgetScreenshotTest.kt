package org.dr460nf1r3.dragoneye.surface.widget

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.ReadProblem
import org.dr460nf1r3.dragoneye.core.surface.Reading
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val FIRING =
    AlertCounts(
        mapOf(
            AlertSeverity.CRITICAL to 2,
            AlertSeverity.WARNING to 5,
            AlertSeverity.INFO to 12,
            AlertSeverity.OTHER to 1,
        ),
    )
private val CALM = AlertCounts(emptyMap())

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class AlertWidgetScreenshotTest {
    @Before
    fun add() {
        addWidget(AlertWidgetReceiver::class)
        store { it.choose(WIDGET, WidgetChoice.Alerts(HOME.id)) }
    }

    @Test
    fun card() = picture("Alerts_card", readBefore(FIRING))

    @Test
    fun large() = picture("Alerts_large", readBefore(FIRING), LARGE)

    @Test
    fun row() = picture("Alerts_row", readBefore(FIRING), ROW)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Alerts_dark", readBefore(FIRING))

    @Test
    fun calm() = picture("Alerts_calm", readBefore(CALM))

    @Test
    fun warning() = picture("Alerts_warning", readBefore(AlertCounts(mapOf(AlertSeverity.WARNING to 3))))

    @Test
    fun stale() = picture("Alerts_stale", readBefore(CALM, Duration.ofHours(1)))

    @Test
    fun staleRow() = picture("Alerts_staleRow", readBefore(FIRING, Duration.ofHours(1)), ROW)

    @Test
    fun unreachable() = picture("Alerts_unreachable", readBefore(FIRING).copy(problem = ReadProblem.UNREACHABLE), LARGE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun german() = picture("Alerts_german", readBefore(FIRING).copy(problem = ReadProblem.UNREACHABLE), LARGE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanRow() = picture("Alerts_german_row", readBefore(FIRING), ROW)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanCard() {
        val reading = readBefore(FIRING, LONG_AGO).copy(problem = ReadProblem.UNREACHABLE)
        picture("Alerts_german_card", reading)
    }

    @Test
    fun nothing() = picture("Alerts_nothing", Reading(last = null, problem = ReadProblem.SIGNED_OUT))

    private fun picture(
        name: String,
        reading: Reading<AlertCounts>,
        place: Place = CARD,
    ) {
        store { it.copy(alerts = mapOf(HOME.id to reading)) }
        AlertWidget().show(place).capture(name)
    }
}
