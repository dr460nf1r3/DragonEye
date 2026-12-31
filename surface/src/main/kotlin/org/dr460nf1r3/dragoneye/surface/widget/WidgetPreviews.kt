package org.dr460nf1r3.dragoneye.surface.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import androidx.collection.intSetOf
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.surfaces
import kotlin.reflect.KClass

/**
 * Gives the launcher a picture of each widget for its list. Android keeps the picture and permits few new ones, so only
 * a widget without a picture gets one. An update of the app removes them.
 */
internal suspend fun Context.publishPreviews() {
    publishPreview(
        AlertWidgetReceiver::class,
        AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD,
    )
    publishPreview(StatWidgetReceiver::class, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
    publishPreview(ChartWidgetReceiver::class, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
}

private suspend fun Context.publishPreview(
    receiver: KClass<out GlanceAppWidgetReceiver>,
    places: Int,
) {
    val provider = ComponentName(this, receiver.java)
    val info = AppWidgetManager.getInstance(this).installedProviders.find { it.provider == provider }
    if (info != null && info.generatedPreviewCategories == 0) {
        val result = GlanceAppWidgetManager(this).setWidgetPreviews(receiver, intSetOf(places))
        if (result != GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS) {
            surfaces.logger().warn("Android refused the preview of ${provider.shortClassName}")
        }
    }
}
