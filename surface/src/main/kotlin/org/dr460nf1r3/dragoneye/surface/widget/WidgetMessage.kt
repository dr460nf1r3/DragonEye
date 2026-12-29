package org.dr460nf1r3.dragoneye.surface.widget

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.size
import androidx.glance.text.Text
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText
import org.dr460nf1r3.dragoneye.core.look.R as Look
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** A widget without a value says why. A part of the [reason] is not readable, so its mark takes the place of it. */
@Composable
internal fun WidgetMessage(
    reason: SurfaceContent.Reason,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val words = text.reason(reason)
    val role = room.roleOf(words)
    if (role == null) {
        IconMark(reason.mark, tone, GlanceModifier.size(WidgetScale.markSize))
    } else {
        Text(words, style = role.style(tone.content))
    }
}

@Composable
internal fun OldMark(
    tone: WidgetTone,
    modifier: GlanceModifier = GlanceModifier,
) {
    IconMark(R.drawable.surface_old, tone, modifier)
}

@Composable
private fun IconMark(
    @DrawableRes icon: Int,
    tone: WidgetTone,
    modifier: GlanceModifier = GlanceModifier,
) {
    Image(
        provider = ImageProvider(icon),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tone.content),
        modifier = modifier,
    )
}

@get:DrawableRes
internal val SurfaceContent.Reason.mark: Int
    get() =
        when (this) {
            SurfaceContent.Reason.NOT_CHOSEN -> Icons.drawable.ui_add
            SurfaceContent.Reason.NO_PROFILE -> R.drawable.surface_no_profile
            SurfaceContent.Reason.NO_ALERTMANAGER -> R.drawable.surface_no_alertmanager
            SurfaceContent.Reason.LOCKED -> Icons.drawable.ui_lock
            SurfaceContent.Reason.WAITING -> R.drawable.surface_waiting
            SurfaceContent.Reason.SIGNED_OUT -> R.drawable.surface_signed_out
            SurfaceContent.Reason.UNREACHABLE -> R.drawable.surface_unreachable
            SurfaceContent.Reason.GONE -> R.drawable.surface_gone
            SurfaceContent.Reason.FAILED -> Look.drawable.look_warning
            SurfaceContent.Reason.CONFIDENTIAL, SurfaceContent.Reason.UNSUPPORTED -> R.drawable.surface_refused
        }
