package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.glance.LocalContext
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

/** How many alerts of one profile fire. The area has the colour of the worst severity. */
@Stable
internal class AlertWidget : SurfaceWidget<AlertCounts>() {
    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<AlertCounts>> = alerts(widget, place)

    override fun sample(context: Context): SurfaceScene<AlertCounts> =
        SurfaceScene(
            profile = context.getString(R.string.surface_sample_profile),
            content =
                SurfaceContent.Current(
                    value = AlertCounts(mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 2)),
                    readAt = context.surfaces.clock().instant(),
                ),
            destination = null,
        )

    @Composable
    override fun Content(
        scene: SurfaceScene<AlertCounts>,
        text: SurfaceText,
        target: Intent,
    ) {
        val content = scene.content
        val title = scene.profile ?: LocalContext.current.getString(R.string.surface_alerts)
        val description = listOf(title, text.tile(content)).joinToString()
        val tone = toneOf(if (content is SurfaceContent.Current) content.value.worst() else null)
        WidgetFrame(tone, description, target) {
            when (content) {
                is SurfaceContent.Current -> {
                    Counts(counts = content.value, title = title, content = content, text = text, tone = tone)
                }

                is SurfaceContent.Stale -> {
                    Counts(counts = content.value, title = title, content = content, text = text, tone = tone)
                }

                is SurfaceContent.Missing -> {
                    WidgetMessage(text.reason(content.reason), tone)
                }
            }
        }
    }
}

internal fun AlertCounts.worst(): Severity = bySeverity.keys.minOrNull()?.look() ?: Severity.OK

internal fun AlertSeverity.look(): Severity =
    when (this) {
        AlertSeverity.CRITICAL -> Severity.CRITICAL
        AlertSeverity.WARNING -> Severity.WARNING
        AlertSeverity.INFO -> Severity.INFO
        AlertSeverity.OTHER -> Severity.NEUTRAL
    }
