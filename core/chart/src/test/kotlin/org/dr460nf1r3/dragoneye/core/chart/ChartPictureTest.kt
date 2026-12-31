package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import org.dr460nf1r3.dragoneye.core.chart.data.ChartColor
import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.chart.theme.ChartColors
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

private val SIZE = IntSize(width = 300, height = 120)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChartPictureTest {
    private val web = seriesOf("web", listOf(10.0, 20.0, 40.0))
    private val db = seriesOf("db", listOf(95.0, 90.0, null))

    @Test
    fun `each line has its last value with the unit of the panel`() {
        val picture = pictureOf(reading())

        assertEquals("Panel", picture.title)
        assertEquals(listOf("web" to "40%", "db" to "90%"), picture.lines.map { it.name to it.value })
    }

    @Test
    fun `a line that the panel or its legend hides, and one without a value, has no last value`() {
        val hidden = FieldVisibility(isHidden = true)
        val outside = FieldVisibility(isHiddenInLegend = true)

        assertEquals(listOf("web"), namesWith("db" to hidden))
        assertEquals(listOf("web"), namesWith("db" to outside))
        val empty = seriesOf("empty", listOf(null, null, null))
        assertEquals(listOf("web"), pictureOf(reading().copy(data = dataOf(web, empty))).lines.map { it.name })
    }

    @Test
    fun `a line has the colour of its series in the app`() {
        listOf(lightColorScheme(), darkColorScheme()).forEach { scheme ->
            val picture = pictureOf(reading())
            val colors = ChartColors(scheme)
            val look = ChartPicture.Look(scheme)

            assertEquals(
                listOf(0, 1).map { colors.colorOf(ChartColor.Slot(it)) },
                picture.lines.map { it.colorIn(look) },
            )
            listOf(true, false).forEach { hasAxes ->
                val drawn = picture.pixels(look, hasAxes)
                picture.lines.forEach { line -> assertTrue(line.name, line.colorIn(look).toArgb() in drawn) }
            }
        }
    }

    @Test
    fun `a line with the colour of its threshold says which state it is`() {
        val options = SAMPLE_LOAD.copy(color = FieldColor("thresholds", null))

        val lines = pictureOf(reading(options)).lines

        assertEquals(listOf(Severity.OK, Severity.CRITICAL), lines.map { it.severity })
        assertEquals(listOf(null, null), pictureOf(reading()).lines.map { it.severity })
    }

    @Test
    fun `more lines than colours are dashed`() {
        val frames = Array(12) { seriesOf("line-$it", listOf(1.0, 2.0, 3.0)) }

        val dashed = pictureOf(reading().copy(data = dataOf(*frames))).lines.map { it.isDashed }

        assertEquals(false to true, dashed.first() to dashed.last())
    }

    @Test
    fun `the thresholds of the panel are in the picture`() {
        val graph = GraphStyle(thresholds = GraphStyle.ThresholdStyle.LINE)
        val look = ChartPicture.Look(lightColorScheme())
        val color = ChartColors(lightColorScheme()).colorOf(Severity.CRITICAL).toArgb()

        assertTrue(color in pictureOf(reading(SAMPLE_LOAD.copy(graph = graph))).pixels(look, hasAxes = false))
        assertTrue(color !in pictureOf(reading()).pixels(look, hasAxes = false))
    }

    @Test
    fun `an old picture is grey, and its marks too`() {
        val look = ChartPicture.Look(lightColorScheme(), isOld = true)
        val picture = pictureOf(reading())

        val colors = picture.pixels(look, hasAxes = true).map(::Color) + picture.lines.map { it.colorIn(look) }

        assertTrue(colors.map { listOf(it.red, it.green, it.blue) }.all { it.max() - it.min() < 0.01f })
    }

    @Test
    fun `another panel has no line, and a problem of the panel is an error`() {
        val stat = reading().run { copy(panel = panel.copy(content = sampleStat())) }
        val missing = reading().run { copy(data = data.copy(unsupportedTransformations = listOf("spatial"))) }

        assertEquals(0, pictureOf(stat).lines.size)
        assertEquals(Outcome.Failure(StackError.TransformationsMissing(listOf("spatial"))), missing.picture())
    }

    private fun namesWith(hidden: Pair<String, FieldVisibility>): List<String> {
        val (name, visibility) = hidden
        val override =
            FieldRules.Override(FieldRules.Matcher.ByName(name), FieldOptions(visibility = visibility))
        val all = reading()
        val rules = all.panel.fields.copy(overrides = listOf(override))
        return pictureOf(all.copy(panel = all.panel.copy(fields = rules))).lines.map { it.name }
    }

    private fun ChartPicture.pixels(
        look: ChartPicture.Look,
        hasAxes: Boolean,
    ): Set<Int> {
        val fonts = createFontFamilyResolver(RuntimeEnvironment.getApplication())
        val image = draw(size = SIZE, density = Density(2f), fonts = fonts, look = look, hasAxes = hasAxes)
        return image
            .toPixelMap()
            .buffer
            .filter { it ushr 24 == 0xFF }
            .toSet()
    }

    private fun pictureOf(reading: PanelReading) = (reading.picture(Locale.ENGLISH) as Outcome.Success).value

    private fun reading(options: FieldOptions = SAMPLE_LOAD) =
        PanelReading(
            panel = panelOf(options = options),
            data = dataOf(web, db),
            zone = ZoneOffset.UTC,
            range = TimeRange(start = Instant.EPOCH, end = Instant.ofEpochMilli(20)),
        )
}
