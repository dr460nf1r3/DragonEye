package org.dr460nf1r3.dragoneye.core.chart

import org.dr460nf1r3.dragoneye.core.chart.data.dataOf
import org.dr460nf1r3.dragoneye.core.chart.data.panelOf
import org.dr460nf1r3.dragoneye.core.chart.data.seriesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleStat
import org.dr460nf1r3.dragoneye.core.dashboard.model.GeomapContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.TextMode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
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
        val shown = reading(sampleStat()).copy(data = dataOf(load.frames.first())).shownValues(Locale.ENGLISH)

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
        assertEquals(emptyList<ShownValue>(), shown(GeomapContent))
    }

    private fun shown(content: PanelContent) = reading(content).shownValues(Locale.ENGLISH)

    private fun reading(content: PanelContent) = PanelReading(panelOf(content, SAMPLE_LOAD), load, ZoneOffset.UTC)
}
