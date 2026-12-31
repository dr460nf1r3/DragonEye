package org.dr460nf1r3.dragoneye.surface.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.glance.appwidget.GlanceAppWidgetManager
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.HOME_CHART
import org.dr460nf1r3.dragoneye.surface.HOME_CPU
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.destination
import org.dr460nf1r3.dragoneye.surface.readBefore
import org.dr460nf1r3.dragoneye.surface.setup.WidgetSetupActivity
import org.dr460nf1r3.dragoneye.surface.stored
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class SurfaceWidgetTest {
    @Test
    fun `a tap opens what the widget shows`() {
        addWidget(AlertWidgetReceiver::class)
        store { old ->
            old
                .choose(WIDGET, WidgetChoice.Alerts(HOME.id))
        }
        assertEquals(SurfaceDestination.Alerts(HOME.id).toString(), openedBy(AlertWidget()).destination)

        store { old ->
            old
                .choose(WIDGET, HOME_CPU)
        }
        assertEquals(SurfaceDestination.Dashboard(HOME.id, "nodes").toString(), openedBy(StatWidget()).destination)

        store { it.choose(WIDGET, HOME_CHART) }
        val panel = SurfaceDestination.PanelPage(HOME.id, "nodes", HOME_CHART.panel)
        assertEquals(panel.toString(), openedBy(ChartWidget()).destination)
    }

    @Test
    fun `a tap on a widget of a deleted profile asks for a new choice`() {
        addWidget(StatWidgetReceiver::class)
        store { old ->
            old
                .choose(WIDGET, HOME_CPU)
        }
        runBlocking { application.graph.profiles.delete(HOME.id) }

        val opened = openedBy(StatWidget())

        assertEquals(WidgetSetupActivity::class.java.name, opened.component?.className)
        assertEquals(WIDGET, opened.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0))
    }

    @Test
    fun `only the home screen shows the name of the profile`() {
        store { old ->
            old
                .choose(WIDGET, WidgetChoice.Alerts(HOME.id))
                .copy(alerts = mapOf(HOME.id to readBefore(AlertCounts(mapOf(AlertSeverity.CRITICAL to 2)))))
        }

        addWidget(AlertWidgetReceiver::class)
        assertTrue("Home" in AlertWidget().show().texts())

        addWidget(AlertWidgetReceiver::class, AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD)
        val onLockScreen = AlertWidget().show().texts()
        assertFalse("Home" in onLockScreen)
        assertTrue("2" in onLockScreen)
    }

    @Test
    fun `a deleted widget leaves nothing`() {
        addWidget(StatWidgetReceiver::class)
        store { old ->
            old
                .choose(WIDGET, HOME_CPU)
        }

        val id = GlanceAppWidgetManager(application).getGlanceIdBy(WIDGET)
        runBlocking { StatWidget().onDelete(application, id) }

        assertFalse(stored.isUsed)
    }

    private fun openedBy(widget: SurfaceWidget<*>): Intent {
        widget.show().click()
        return shadowOf(application).nextStartedActivity
    }
}

private fun View.texts(): List<String> = descendants().filterIsInstance<TextView>().map { it.text.toString() }.toList()
