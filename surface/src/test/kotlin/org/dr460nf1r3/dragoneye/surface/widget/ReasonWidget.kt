package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The [original] without a value for the [reason], also for a reason that needs another state of the app. */
@Stable
internal class ReasonWidget<T>(
    private val original: SurfaceWidget<T>,
    reason: SurfaceContent.Reason,
) : SurfaceWidget<T>() {
    private val scene: SurfaceScene<T> =
        SurfaceScene(profile = null, content = SurfaceContent.Missing(reason), destination = null)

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
