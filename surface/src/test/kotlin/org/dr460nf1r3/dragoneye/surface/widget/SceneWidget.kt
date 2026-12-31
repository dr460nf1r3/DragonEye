package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.glance.appwidget.SizeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The [original] without a value for the [reason], also for a reason that needs another state of the app. */
internal fun <T> reasonWidget(
    original: SurfaceWidget<T>,
    reason: SurfaceContent.Reason,
): SurfaceWidget<T> = SceneWidget(original, SurfaceScene(null, SurfaceContent.Missing(reason), null))

/** The [original] as the list of widgets of the launcher shows it. */
internal fun <T> sampleWidget(original: SurfaceWidget<T>): SurfaceWidget<T> =
    SceneWidget(original, original.sample(application))

@Stable
private class SceneWidget<T>(
    private val original: SurfaceWidget<T>,
    private val scene: SurfaceScene<T>,
) : SurfaceWidget<T>() {
    override val sizeMode: SizeMode = original.sizeMode

    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<T>> = flowOf(scene)

    override fun sample(context: Context): SurfaceScene<T> = scene

    @Composable
    override fun Content(
        scene: SurfaceScene<T>,
        text: SurfaceText,
        target: Intent,
    ) = original.Content(scene, text, target)
}
