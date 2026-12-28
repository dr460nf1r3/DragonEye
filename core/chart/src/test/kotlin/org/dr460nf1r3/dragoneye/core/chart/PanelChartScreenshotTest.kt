package org.dr460nf1r3.dragoneye.core.chart

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val ALL =
    SCENES + OPTION_SCENES + PIE_SCENES + BAR_SCENES + TABLE_SCENES + TIMELINE_SCENES + HISTOGRAM_SCENES +
        HEATMAP_SCENES

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelChartScreenshotTest(
    private val name: String,
) {
    private val scene = ALL.getValue(name)

    @Test
    @Config(qualifiers = "w480dp-h900dp-notnight")
    fun light() {
        capturePanel("${name}_light", scene.panel, scene.data)
    }

    @Test
    @Config(qualifiers = "w480dp-h900dp-night")
    fun dark() {
        capturePanel("${name}_dark", scene.panel, scene.data)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-notnight")
    fun expanded() {
        capturePanel(name = "${name}_expanded", panel = scene.panel, data = scene.data, size = EXPANDED)
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun names(): List<Array<Any>> = ALL.keys.map { arrayOf(it) }
    }
}
