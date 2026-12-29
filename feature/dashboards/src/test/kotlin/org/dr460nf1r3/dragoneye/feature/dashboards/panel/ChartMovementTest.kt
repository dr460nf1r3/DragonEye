package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.panel
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val STEPS = 20

// The labels of the value axis change with the visible data, so the plot gets a little wider or narrower.
private const val LABEL_CHANGE = 0.01
private val CPU = panel("cpu")

/** The view model keeps the time of the chart, and its answer to a movement comes after the next one. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h860dp")
class ChartMovementTest {
    @get:Rule
    val compose = createComposeRule()

    private val key = CPU.key
    private val screens =
        ScreenEnvironment().apply {
            serve(dashboard(row(CPU)))
            viewer.panelStates.value = mapOf(key to ready())
        }

    @Test
    fun `a chart moves as far as the finger, however many movements are in a frame`() {
        val viewModel = screens.panel(key.value)
        compose.setContent { DragonEyeTheme(isMotionRemoved = true, content = panelScreen(key, viewModel)) }
        compose.settle()
        compose.waitFor(hasContentDescription("cpu. ", substring = true))

        val movements =
            mapOf(
                "all in one frame" to movedBy(viewModel, frameMillis = 0),
                "one in each frame" to movedBy(viewModel, frameMillis = 16),
            )
        val slow = movedBy(viewModel, frameMillis = 100)

        movements.forEach { (name, moved) -> assertEquals(name, slow, moved, slow * LABEL_CHANGE) }
    }

    private fun movedBy(
        viewModel: FullScreenPanelViewModel,
        frameMillis: Long,
    ): Double {
        val before = viewModel.start()
        compose.onNode(hasContentDescription("cpu. ", substring = true)).performTouchInput {
            down(Offset(x = width * 0.8f, y = centerY))
            repeat(STEPS) { moveBy(Offset(x = -10f, y = 0f), frameMillis) }
            up()
        }
        compose.settle()
        return (viewModel.start() - before).toDouble()
    }

    private fun FullScreenPanelViewModel.start(): Long =
        checkNotNull((state.value as FullScreenPanelState.Content).viewport).start.toEpochMilli()
}
