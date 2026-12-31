package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.feature.dashboards.ScreenEnvironment
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard.DashboardState
import org.dr460nf1r3.dragoneye.feature.dashboards.row
import org.dr460nf1r3.dragoneye.feature.dashboards.show
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.ZoneId
import org.dr460nf1r3.dragoneye.feature.dashboards.panel as chart

/** A link opens the panel first. The screen of its dashboard is below it and starts later. */
class PanelFromLinkTest {
    @get:Rule
    val main = MainDispatcher()

    private val screens = ScreenEnvironment().apply { serve(dashboard(row(chart("cpu")))) }
    private val window = TimeWindow(from = "now-7d", to = "now")
    private val job = VariableValue.Chosen(listOf(VariableOption(text = "node", value = "node")))
    private val start =
        DashboardStart(
            window = window,
            selection = VariableSelection(mapOf("job" to job)),
            timeZone = DashboardZone.Fixed("Asia/Tokyo"),
        )

    @Test
    fun `the panel has the time, the zone and the variables of the link`() =
        runTest {
            val content = show(screens.panel("cpu", start = start))

            assertEquals(ZoneId.of("Asia/Tokyo"), content.zone)
            assertEquals(
                window,
                screens
                    .shared()
                    .choices.value.window,
            )
            assertEquals(
                mapOf("job" to job),
                screens
                    .shared()
                    .choices.value.selection.values,
            )
        }

    @Test
    fun `the dashboard below takes over what the panel shows`() =
        runTest {
            val panel = ViewModelStore().keep(screens.panel("cpu", start = start))
            val dashboard = screens.dashboard()
            panel.clear()

            show(dashboard.state)

            val content = dashboard.state.value as DashboardState.Content
            assertEquals(window, content.window)
            assertEquals(ZoneId.of("Asia/Tokyo"), content.zone)
        }

    @Test
    fun `a closed panel leaves nothing for the next visit`() =
        runTest {
            ViewModelStore().keep(screens.panel("cpu", start = start)).clear()

            assertEquals(
                null,
                screens
                    .shared()
                    .choices.value.window,
            )
        }

    @Test
    fun `another link gives the open dashboard its zone`() =
        runTest {
            val dashboard = screens.dashboard()
            show(dashboard.state)

            show(screens.panel("cpu", start = DashboardStart(timeZone = DashboardZone.Fixed("Asia/Tokyo"))))

            assertEquals(ZoneId.of("Asia/Tokyo"), (dashboard.state.value as DashboardState.Content).zone)
        }

    private fun TestScope.show(viewModel: FullScreenPanelViewModel): FullScreenPanelState.Content {
        show(viewModel.state)
        return viewModel.state.value as FullScreenPanelState.Content
    }

    private fun ViewModelStore.keep(viewModel: ViewModel) = apply { put("panel", viewModel) }
}
