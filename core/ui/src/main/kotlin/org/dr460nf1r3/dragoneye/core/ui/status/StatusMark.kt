package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.look.MARK_ICON_SHARE
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Shows a [severity] by shape, icon and colour. A change morphs the shape.
 *
 * The [contentDescription] is null when a text next to the mark says the same.
 */
@Composable
public fun StatusMark(
    severity: Severity,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val color by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.colorOf(severity),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "status color",
    )
    val outline = rememberMorphingOutline(severity.polygon)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).drawBehind { drawPath(outline.pathFor(this.size), color) },
    ) {
        Icon(
            painter = painterResource(severity.icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.iconColorOn(severity),
            modifier = Modifier.size(size * MARK_ICON_SHARE),
        )
    }
}

/** All marks next to each other, for the preview and the screenshots. */
@Composable
internal fun SeverityMarks(modifier: Modifier = Modifier) {
    val spacing = MaterialTheme.spacing
    Row(modifier.padding(spacing.screenMargin), Arrangement.spacedBy(spacing.markGap)) {
        Severity.entries.forEach { StatusMark(it, contentDescription = it.name) }
    }
}

@PreviewLightDark
@Composable
private fun StatusMarkPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        Surface { SeverityMarks() }
    }
}
