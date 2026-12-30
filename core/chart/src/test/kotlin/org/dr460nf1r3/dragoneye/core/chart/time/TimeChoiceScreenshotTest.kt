package org.dr460nf1r3.dragoneye.core.chart.time

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

private val END = Instant.parse("2026-03-10T12:00:00Z")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class TimeChoiceScreenshotTest {
    @Test
    fun quick() = choice("Time_quick", TimeWindow(from = "now-3h", to = "now"))

    @Test
    fun absolute() = choice("Time_absolute", TimeWindow(from = "now-3h", to = "now-1m"))

    private fun choice(
        name: String,
        window: TimeWindow,
    ) = picture(name) {
        val period = TimeRange(start = END - Duration.ofHours(3), end = END)
        TimeChoice(window = window, period = period, zone = ZoneId.of("UTC"), onChoose = {}, onClose = {})
    }
}
