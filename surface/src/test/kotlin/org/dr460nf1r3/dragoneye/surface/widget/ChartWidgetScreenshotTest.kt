package org.dr460nf1r3.dragoneye.surface.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.chartOf
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

internal val LOW_CHART = DpSize(width = 203.dp, height = 110.dp)
internal val TALL_CHART = DpSize(width = 300.dp, height = 300.dp)
internal val ONE_LINE = chartOf("web-1" to 42.0)
internal val THREE_LINES = chartOf("web-1" to 42.0, "web-2" to 91.0, "database-primary" to 63.0)
internal val MANY_LINES =
    chartOf(*Array(12) { "node-exporter-$it" to 5.0 + it * 7 }, title = "Arbeitsspeicher aller Server im Cluster")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = SurfaceApplication::class, qualifiers = PHONE)
class ChartWidgetScreenshotTest {
    @Test
    fun low() = picture("Chart_low", THREE_LINES, LOW_CHART)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun lowInTheDark() = picture("Chart_low_dark", THREE_LINES, LOW_CHART)

    @Test
    fun oneLine() = picture("Chart_one", ONE_LINE)

    @Test
    fun large() = picture("Chart_large", THREE_LINES)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun largeInTheDark() = picture("Chart_large_dark", THREE_LINES)

    @Test
    fun manyLines() = picture("Chart_many", MANY_LINES)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun tall() = picture("Chart_tall_dark", MANY_LINES, TALL_CHART)

    @Test
    fun coloursOfTheThresholds() {
        val fields = THREE_LINES.panel.fields
        val colored = fields.copy(defaults = fields.defaults.copy(color = FieldColor("thresholds", null)))
        picture("Chart_thresholds", THREE_LINES.copy(panel = THREE_LINES.panel.copy(fields = colored)))
    }

    @Test
    fun stale() = picture("Chart_stale", THREE_LINES, age = Duration.ofHours(1))

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun germanUnreachable() = unreachable("Chart_german_dark", LARGE)

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun germanLow() = unreachable("Chart_german_low", LOW_CHART)

    @Test
    @Config(fontScale = 2f)
    fun largestFont() {
        picture("Chart_low_font", THREE_LINES, LOW_CHART)
        picture("Chart_large_font", THREE_LINES)
        picture("Chart_tall_font", THREE_LINES, TALL_CHART)
    }

    @Test
    fun noData() = picture("Chart_empty", chartOf())

    @Test
    fun locked() {
        application.graph.lock.enabled.value = true
        picture("Chart_locked", THREE_LINES)
    }

    @Test
    fun sample() {
        addWidget(ChartWidgetReceiver::class, sizes = listOf(LARGE))
        sampleWidget(ChartWidget()).show(LARGE).capture("Chart_sample")
    }

    private fun picture(
        name: String,
        reading: PanelReading,
        size: DpSize = LARGE,
        age: Duration = Duration.ZERO,
    ) = chartWidget(readBefore(reading.toStored(), age), listOf(size)).show(size).capture(name)

    private fun unreachable(
        name: String,
        size: DpSize,
    ) = chartWidget(unreachable(MANY_LINES.toStored()), listOf(size)).show(size).capture(name)
}
