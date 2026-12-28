package org.dr460nf1r3.dragoneye.surface.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.children
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.compose
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.installLauncherActivity
import org.dr460nf1r3.dragoneye.testing.screens.pathOf
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import kotlin.reflect.KClass

internal const val WIDGET = 1

/** The sizes that a launcher gives to the three layouts. */
internal val ROW = Place(layout = WidgetScale.row, space = DpSize(width = 170.dp, height = 64.dp))
internal val CARD = Place(layout = WidgetScale.card, space = DpSize(width = 220.dp, height = 130.dp))
internal val LARGE = Place(layout = WidgetScale.largeCard, space = DpSize(width = 300.dp, height = 200.dp))

/** A widget shows a date in front of this time, which is the longest form. */
internal val LONG_AGO: Duration = Duration.ofDays(2)

internal data class Place(
    val layout: DpSize,
    val space: DpSize,
)

internal fun store(change: (SurfaceState) -> SurfaceState) =
    runBlocking { application.graph.surfaceStore().update(change) }

/** Tells Android that the user has this widget. */
internal fun addWidget(
    receiver: KClass<out GlanceAppWidgetReceiver>,
    hostCategory: Int = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
) {
    val info = AppWidgetProviderInfo().apply { provider = ComponentName(application, receiver.java) }
    val manager = AppWidgetManager.getInstance(application)
    shadowOf(manager).addBoundWidget(WIDGET, info)
    val options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, hostCategory) }
    manager.updateAppWidgetOptions(WIDGET, options)
    installLauncherActivity()
}

/** What the launcher shows for the widget now. */
internal fun SurfaceWidget<*>.show(place: Place = CARD): View {
    val id = GlanceAppWidgetManager(application).getGlanceIdBy(WIDGET)
    return show(runBlocking { compose(application, id, size = place.layout) }, place)
}

internal fun show(
    views: RemoteViews,
    place: Place = CARD,
): View {
    val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    val density = activity.resources.displayMetrics.density
    val host = FrameLayout(activity).apply { setBackgroundColor(Color.GRAY) }
    host.addView(views.apply(activity, host))
    val width = (place.space.width.value * density).toInt()
    val height = (place.space.height.value * density).toInt()
    activity.setContentView(host, FrameLayout.LayoutParams(width, height))
    return host
}

internal fun View.capture(name: String) = captureRoboImage(pathOf(name))

internal fun View.click() {
    descendants().first { it.hasOnClickListeners() }.performClick()
}

internal fun View.descendants(): Sequence<View> =
    sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) children.forEach { yieldAll(it.descendants()) }
    }
