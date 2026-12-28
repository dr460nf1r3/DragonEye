package org.dr460nf1r3.dragoneye.surface.setup

import android.app.Activity
import android.appwidget.AppWidgetManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.ThemeColors
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.stored
import org.dr460nf1r3.dragoneye.surface.widget.AlertWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.widget.WIDGET
import org.dr460nf1r3.dragoneye.surface.widget.addWidget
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
