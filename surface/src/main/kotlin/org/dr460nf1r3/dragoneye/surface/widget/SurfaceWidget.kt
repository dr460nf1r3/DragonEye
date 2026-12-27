package org.dr460nf1r3.dragoneye.surface.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.core.surface.remove
import org.dr460nf1r3.dragoneye.surface.setup.WidgetSetupActivity
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** Draws the stored value and follows it while Glance keeps the widget open. It never reads from the server. */
@Stable
internal abstract class SurfaceWidget<T> : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(setOf(WidgetScale.row, WidgetScale.card, WidgetScale.largeCard))
    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(WidgetScale.card))

    abstract fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<T>>

    /** What the list of widgets of the launcher shows. It never has a value of the user. */
    abstract fun sample(context: Context): SurfaceScene<T>

    @Composable
    abstract fun Content(
        scene: SurfaceScene<T>,
        text: SurfaceText,
        target: Intent,
    )

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val widget = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val place = placeOf(AppWidgetManager.getInstance(context).getAppWidgetOptions(widget))
        val scenes = context.surfaces.scenes().run { scenesOf(widget, place) }
        val first = scenes.first()
        provideContent {
            val scene by produceState(first, scenes) { scenes.collect { value = it } }
            GlanceTheme { Content(scene, context.surfaces.text(), context.targetOf(scene, widget)) }
        }
    }

    override suspend fun providePreview(
        context: Context,
        widgetCategory: Int,
    ) {
        val sample = sample(context)
        provideContent {
            GlanceTheme { Content(sample, context.surfaces.text(), context.surfaces.surfaceLinks().open(null)) }
        }
    }

    override suspend fun onDelete(
        context: Context,
        glanceId: GlanceId,
    ) {
        val widget = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        context.surfaces.surfaceStore().update { it.remove(widget) }
    }
}

/** A widget without a profile has nothing to open, so a tap asks for a new choice. */
internal fun Context.targetOf(
    scene: SurfaceScene<*>,
    widget: Int,
): Intent = scene.destination?.let { surfaces.surfaceLinks().open(it) } ?: WidgetSetupActivity.intentOf(this, widget)

internal fun placeOf(options: Bundle): WidgetPlace {
    val category = options.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY)
    val isLockScreen = category and AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD != 0
    return if (isLockScreen) WidgetPlace.LOCK_SCREEN else WidgetPlace.HOME_SCREEN
}
