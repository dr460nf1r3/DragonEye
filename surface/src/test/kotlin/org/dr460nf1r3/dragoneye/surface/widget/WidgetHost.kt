package org.dr460nf1r3.dragoneye.surface.widget

import android.R.attr
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.Color
import android.os.Bundle
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.annotation.XmlRes
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.children
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.installLauncherActivity
import org.dr460nf1r3.dragoneye.testing.screens.pathOf
import org.junit.Assert.assertEquals
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.xmlpull.v1.XmlPullParser
import java.time.Duration
import kotlin.math.hypot
import kotlin.reflect.KClass

internal const val WIDGET = 1

/** The space of a widget on a phone, one for each way to draw it. */
internal val ROW = DpSize(width = 203.dp, height = 64.dp)
internal val CARD = DpSize(width = 220.dp, height = 130.dp)
internal val LARGE = DpSize(width = 300.dp, height = 200.dp)

/** A widget shows a date in front of this time, which is the longest form. */
internal val LONG_AGO: Duration = Duration.ofDays(2)

/** The smallest size that the metadata of a widget permits. It has no smaller width for a change of the size. */
internal fun smallestSizeOf(
    @XmlRes metadata: Int,
): DpSize {
    val resources = application.resources
    val density = resources.displayMetrics.density
    return resources.getXml(metadata).use { parser ->
        var event = parser.eventType
        while (event != XmlPullParser.START_TAG) event = parser.next()
        resources.obtainAttributes(parser, intArrayOf(attr.minWidth, attr.minResizeHeight)).use { values ->
            DpSize(
                width = (values.getDimension(0, 0f) / density).dp,
                height = (values.getDimension(1, 0f) / density).dp,
            )
        }
    }
}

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
internal fun SurfaceWidget<*>.show(size: DpSize = CARD): View = show(viewsFor(size), size)

/** The same without a window, which needs much less memory. It has no picture, but each part has its place. */
internal fun SurfaceWidget<*>.arrange(size: DpSize): View {
    val host = FrameLayout(application)
    host.addView(viewsFor(size).apply(application, host))
    val density = application.resources.displayMetrics.density
    val width = (size.width.value * density).toInt()
    val height = (size.height.value * density).toInt()
    host.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
    )
    host.layout(0, 0, width, height)
    return host
}

private fun SurfaceWidget<*>.viewsFor(size: DpSize): RemoteViews {
    val id = GlanceAppWidgetManager(application).getGlanceIdBy(WIDGET)
    return runBlocking { compose(application, id, size = layoutFor(size)) }
}

// Android takes the layout that is the nearest one of all that fit, or the smallest one if none fits.
private fun SurfaceWidget<*>.layoutFor(size: DpSize): DpSize {
    val layouts = (sizeMode as SizeMode.Responsive).sizes
    return layouts
        .filter { it.width <= size.width && it.height <= size.height }
        .minByOrNull { hypot(x = (size.width - it.width).value, y = (size.height - it.height).value) }
        ?: layouts.minBy { it.width.value * it.height.value }
}

internal fun show(
    views: RemoteViews,
    size: DpSize = CARD,
): View {
    val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    val density = activity.resources.displayMetrics.density
    val host = FrameLayout(activity).apply { setBackgroundColor(Color.GRAY) }
    host.addView(views.apply(activity, host))
    val width = (size.width.value * density).toInt()
    val height = (size.height.value * density).toInt()
    activity.setContentView(host, FrameLayout.LayoutParams(width, height))
    shadowOf(Looper.getMainLooper()).idle()
    return host
}

/** Compares the widget with its reference image. Only a text of [canEnd] can end with an ellipsis. */
internal fun View.capture(
    name: String,
    canEnd: Set<String> = CAN_END,
) {
    captureRoboImage(pathOf(name))
    assertEquals(emptyList<String>(), cutTexts(canEnd))
}

internal fun View.click() {
    descendants().first { it.hasOnClickListeners() }.performClick()
}

internal fun View.descendants(): Sequence<View> =
    sequence {
        yield(this@descendants)
        if (this@descendants is ViewGroup) children.forEach { yieldAll(it.descendants()) }
    }
