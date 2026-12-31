package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.chart.ChartPicture
import org.dr460nf1r3.dragoneye.core.chart.picture
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** The chart of one time series panel below the last values of its lines. */
@Stable
internal class ChartWidget(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SurfaceWidget<ChartPicture>() {
    /** A picture for another size would have a text that is stretched. */
    override val sizeMode: SizeMode = SizeMode.Exact

    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(DpSize(width = 280.dp, height = 200.dp)))

    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<ChartPicture>> = chart(widget).map { it.toPicture() }.flowOn(dispatcher)

    override fun sample(context: Context): SurfaceScene<ChartPicture> {
        val now = context.surfaces.clock().instant()
        return SurfaceScene(
            profile = null,
            content = SurfaceContent.Current(sampleChart(context, now), now),
            destination = null,
        )
    }

    @Composable
    override fun Content(
        scene: SurfaceScene<ChartPicture>,
        text: SurfaceText,
        target: Intent,
    ) {
        val content = scene.content
        val picture = content.valueOrNull()
        val tone = toneOf(Severity.NEUTRAL.takeIf { content is SurfaceContent.Current })
        val title = picture?.title ?: LocalContext.current.getString(R.string.surface_chart)
        val description = text.describe(title, picture?.values().orEmpty(), content)
        WidgetFrame(tone, description = description, target = target) {
            if (content is SurfaceContent.Missing) {
                WidgetMessage(content.reason, text, tone)
            } else if (picture != null) {
                ChartParts(picture = picture, content = content, text = text, tone = tone)
            }
        }
    }
}

// After an update of the app, the next refresh stores a chart that is readable.
internal fun SurfaceScene<StoredChart>.toPicture(): SurfaceScene<ChartPicture> {
    val picture = (content.valueOrNull()?.reading()?.picture() as? Outcome.Success)?.value
    val shown =
        when (val stored = content) {
            is SurfaceContent.Missing -> stored
            is SurfaceContent.Current -> picture?.let { SurfaceContent.Current(it, stored.readAt) }
            is SurfaceContent.Stale -> picture?.let { SurfaceContent.Stale(it, stored.readAt, stored.problem) }
        }
    return SurfaceScene(profile, shown ?: SurfaceContent.Missing(SurfaceContent.Reason.WAITING), destination)
}
