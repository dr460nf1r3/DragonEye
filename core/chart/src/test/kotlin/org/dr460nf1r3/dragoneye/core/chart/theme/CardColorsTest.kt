package org.dr460nf1r3.dragoneye.core.chart.theme

import androidx.compose.material3.lightColorScheme
import org.dr460nf1r3.dragoneye.core.chart.panel.valuesOf
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_LOAD
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldColor
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Stat.ColorMode
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf
import org.junit.Assert.assertEquals
import org.junit.Test

private val STATES = SAMPLE_LOAD.copy(color = FieldColor("thresholds", fixed = null))

class CardColorsTest {
    private val scheme = lightColorScheme()
    private val colors = ChartColors(scheme)

    @Test
    fun `only a problem colours the card of a value`() {
        assertEquals(
            listOf(null, Severity.WARNING, Severity.CRITICAL).map { it?.let(scheme::containerOf) },
            cards(ColorMode.VALUE),
        )
    }

    @Test
    fun `the background of the dashboard has the colour of each value`() {
        val all = listOf(Severity.OK, Severity.WARNING, Severity.CRITICAL).map(scheme::containerOf)

        assertEquals(all, cards(ColorMode.BACKGROUND))
        assertEquals(all, cards(ColorMode.BACKGROUND_SOLID))
    }

    @Test
    fun `a dashboard without colours has none on the card`() {
        assertEquals(listOf(null, null, null), cards(ColorMode.NONE))
    }

    private fun cards(mode: ColorMode) =
        listOf(20.0, 75.0, 95.0).map { value ->
            colors.cardColors(valuesOf("web" to listOf(value), options = STATES).single(), mode)
        }
}
