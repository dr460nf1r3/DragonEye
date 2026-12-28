package org.dr460nf1r3.dragoneye.core.chart

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.chart.panel.ANY_TOUCH
import org.dr460nf1r3.dragoneye.core.chart.sample.SAMPLE_RANGE
import org.dr460nf1r3.dragoneye.core.chart.sample.sampleData
import org.dr460nf1r3.dragoneye.core.chart.sample.samplePanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.state.LocalPanelLogger
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.screens.awaitCalculation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * No number of the data or of the options can end the app. An error in the layout or in the drawing of a panel cannot
 * be caught, so each case is calculated, drawn and operated.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h700dp")
class HostileNumbersTest(
    type: String,
) {
    @get:Rule
    val compose = createComposeRule()

    private val content = chartOfType(type)
    private val logger = FakeLogger()
    private var case by mutableStateOf<HostileCase?>(null)
    private var isLarge by mutableStateOf(false)

    @Test
    fun `each number of the values is drawn`() = assertDrawn(hostileValues())

    @Test
    fun `each time is drawn`() = assertDrawn(hostileTimes())

    @Test
    fun `each number of the settings of a field is drawn`() = assertDrawn(hostileSettings())

    @Test
    fun `each number of the options of the type is drawn`() = assertDrawn(hostileOptions(content))

    @Test
    fun `each number of buckets that are counted is drawn`() = assertDrawn(hostileBuckets())

    private fun assertDrawn(cases: List<HostileCase>) {
        val broken = cases.flatMap { listOfNotNull(problemOf(it, isLarge = false), problemOf(it, isLarge = true)) }
        assertEquals("", broken.joinToString("\n"))
    }

    private fun problemOf(
        next: HostileCase,
        isLarge: Boolean,
    ): String? {
        logger.lines.clear()
        val isFirst = case == null
        val error =
            runCatching {
                this.isLarge = isLarge
                case = next
                if (isFirst) show()
                compose.awaitCalculation()
                compose.onRoot().captureToImage()
                if (isLarge) operate()
            }.exceptionOrNull()
        if (error != null) throw AssertionError("${next.name}, large: $isLarge", error)
        return logger.lines.firstOrNull()?.let { "${next.name}, large: $isLarge: $it" }
    }

    private fun operate() {
        val actions =
            compose.onAllNodes(OPERATED).fetchSemanticsNodes().flatMap { it.config[SemanticsActions.CustomActions] }
        actions.forEach { action ->
            compose.runOnUiThread { action.action() }
            compose.awaitCalculation()
        }
        compose.onRoot().captureToImage()
    }

    private fun show() =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                CompositionLocalProvider(LocalPanelLogger provides logger) {
                    case?.let { key(it, isLarge) { Shown(it, it.content ?: content, isLarge) } }
                }
            }
        }

    companion object {
        private val OPERATED = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)

        @JvmStatic
        @Parameters(name = "{0}")
        fun parameters() = eachChartType()
    }
}

@Composable
private fun Shown(
    case: HostileCase,
    content: PanelContent,
    isLarge: Boolean,
) {
    val panel = samplePanel(content, options = case.options)
    val data = sampleData(*case.frames.toTypedArray())
    var viewport by remember { mutableStateOf(SAMPLE_RANGE) }
    Column(Modifier.size(width = 380.dp, height = if (isLarge) 600.dp else 200.dp)) {
        if (isLarge && panel.content.isZoomable) {
            ZoomableChart(panel = panel, data = data, viewport = viewport, onViewportChange = { viewport = it })
        } else {
            PanelChart(
                panel = panel,
                data = data,
                range = SAMPLE_RANGE.takeIf { case.hasRange },
                touch = ANY_TOUCH.takeIf { isLarge },
            )
        }
    }
}
