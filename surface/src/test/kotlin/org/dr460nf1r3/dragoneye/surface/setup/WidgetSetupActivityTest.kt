package org.dr460nf1r3.dragoneye.surface.setup

import android.app.Activity
import android.appwidget.AppWidgetManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.surface.HOME_CHART
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.chartOf
import org.dr460nf1r3.dragoneye.surface.panelOf
import org.dr460nf1r3.dragoneye.surface.readingOf
import org.dr460nf1r3.dragoneye.surface.stored
import org.dr460nf1r3.dragoneye.surface.widget.AlertWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.widget.ChartWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.widget.StatWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.widget.WIDGET
import org.dr460nf1r3.dragoneye.surface.widget.addWidget
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class WidgetSetupActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun `a choice keeps the widget`() {
        addWidget(AlertWidgetReceiver::class)
        val activity = open()
        assertEquals(Activity.RESULT_CANCELED, shadowOf(activity).resultCode)

        compose.onNodeWithText("Office").performClick()
        compose.waitFor("a choice does not close the screen") { activity.isFinishing }

        assertEquals(Activity.RESULT_OK, shadowOf(activity).resultCode)
        assertEquals(WIDGET, shadowOf(activity).resultIntent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0))
        assertEquals(WidgetChoice.Alerts(OFFICE.id), stored.widgets[WIDGET])
    }

    @Test
    fun `the user chooses the value of a variable for the widget`() {
        val panels = application.graph.panels
        application.graph.catalog.summaries += summaryOf("nodes")
        panels.dashboards["nodes"] = listOf(readingOf(panelOf("7", title = "CPU")))
        panels.variables[PanelKey("7")] = setOf(VariableKey("host"))
        panels.resolution = { selection ->
            val host = customVariable("host", listOf("web-1", "web-2"))
            val variables = listOf(host.copy(value = selection.values["host"] ?: host.value))
            snapshot(uid = "nodes", title = "Nodes").resolved.copy(variables = variables)
        }
        addWidget(StatWidgetReceiver::class)
        val activity = open()

        listOf("Home", "nodes", "CPU", "host", "web-2", "Save").forEach { compose.onNodeWithText(it).performClick() }
        compose.waitFor("The app did not close the setup") { activity.isFinishing }

        val selection = VariableSelection(mapOf("host" to VariableValue.Chosen(listOf(option("web-2")))))
        assertEquals(HOME_CPU.copy(selection = selection), stored.widgets[WIDGET])
    }

    @Test
    fun `a chart widget gets a chart`() {
        application.graph.catalog.summaries += summaryOf("nodes")
        application.graph.panels.dashboards["nodes"] = listOf(chartOf("web-1" to 42.0))
        addWidget(ChartWidgetReceiver::class)
        val activity = open()

        listOf("Home", "nodes", "CPU load").forEach { compose.onNodeWithText(it).performClick() }
        compose.waitFor("The app did not close the setup") { activity.isFinishing }

        assertEquals(HOME_CHART, stored.widgets[WIDGET])
    }

    @Test
    fun `the names of the profiles are behind the app lock`() {
        application.graph.gate().isOpen = false
        addWidget(AlertWidgetReceiver::class)
        open()
        compose.onNodeWithText("Office").assertDoesNotExist()

        application.graph.gate().isOpen = true

        compose.onNodeWithText("Office").assertIsDisplayed()
    }

    @Test
    fun `the screen has the colours of the settings`() {
        addWidget(AlertWidgetReceiver::class)
        open()
        compose.onNodeWithText("Office").assertIsDisplayed()
        val wallpaper = application.graph.gate().primary

        val settings = application.graph.appearance()
        settings.appearance.value = Appearance(colors = ThemeColors.BRAND)
        compose.waitForIdle()

        assertNotEquals(wallpaper, application.graph.gate().primary)
    }

    @Test
    fun `a widget that does not exist closes the screen`() = assertTrue(open().isFinishing)

    private fun open(): WidgetSetupActivity =
        Robolectric
            .buildActivity(WidgetSetupActivity::class.java, WidgetSetupActivity.intentOf(application, WIDGET))
            .setup()
            .get()
}

private fun summaryOf(uid: String) =
    DashboardSummary(uid = uid, title = uid, folder = null, tags = emptyList(), isStarred = false)
