package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

class ShownValueTest {
    private val load = dataOf(seriesOf("web", listOf(10.0, 20.0)), seriesOf("db", listOf(95.0, null)))

    @Test
    fun `has the reduced value, its name and the severity of its threshold`() {
        assertEquals(
            listOf(
                ShownValue(name = "web", text = "20%", severity = Severity.OK),
                ShownValue(name = "db", text = "95%", severity = Severity.CRITICAL),
            ),
            shown(sampleStat()),
        )
    }

    @Test
    fun `one value needs no name`() {
        val shown = valuesOf(reading(sampleStat()).copy(data = dataOf(load.frames.first())))

        assertEquals(listOf(null), shown.map { it.name })
    }

    @Test
    fun `a panel that shows only names has no value`() {
        assertEquals(listOf(null, null), shown(sampleStat().copy(textMode = TextMode.NAME)).map { it.text })
    }

    @Test
    fun `a panel without colour has no severity`() {
        assertEquals(listOf(null, null), shown(sampleStat(ColorMode.NONE)).map { it.severity })
    }

    @Test
    fun `another panel has no value to show`() {
        assertEquals(emptyList<ShownValue>(), shown(UNSUPPORTED))
    }

    @Test
    fun `values without their transformation are an error, because they can look correct`() {
        val reading = reading(sampleStat())

        assertEquals(
            Outcome.Failure(StackError.TransformationsMissing(listOf("spatial"))),
            reading.copy(data = reading.data.copy(unsupportedTransformations = listOf("spatial"))).shownValues(),
        )
    }

    @Test
    fun `an expression without an effect is an error, because there is no place for a notice`() {
        val refused = RefusedRegex("/(/", isSlow = false)
        val reading = reading(sampleStat()).copy(data = load.copy(refusedRegexes = listOf(refused)))

        assertEquals(
            Outcome.Failure(StackError.RegexRefused("/(/", isSlow = false)),
            reading.shownValues(Locale.ENGLISH),
        )
    }

    private fun valuesOf(reading: PanelReading) = (reading.shownValues(Locale.ENGLISH) as Outcome.Success).value

    private fun shown(content: PanelContent) = valuesOf(reading(content))

    private fun reading(content: PanelContent) =
        PanelReading(panel = panelOf(content, SAMPLE_LOAD), data = load, zone = ZoneOffset.UTC, range = SAMPLE_RANGE)
}
