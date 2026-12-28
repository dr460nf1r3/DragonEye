package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import java.time.Instant
import java.time.ZoneOffset

private val BAR_WIDTH = 4.dp
private val TOUCH_HEIGHT = 48.dp

/**
 * One line of a log: its time, its level as a word and as the colour of the bar, and the start of its text. Without
 * [isWrapped], the text is on one line that scrolls to the side. The place around the row sets the margin at the sides.
 * The row has no time if [time] is null, and it is not a button if [onClick] is null.
 */
@Composable
public fun LogLineRow(
    line: LogLine,
    time: ShownTime?,
    isWrapped: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isLevelShown: Boolean = true,
) {
    val spacing = MaterialTheme.spacing
    val level = remember(line, isLevelShown) { if (isLevelShown) line.level else null }
    val heading = lineHeading(line, time, level)
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .touchable(onClick)
                .padding(vertical = spacing.lineGap)
                .levelBar(level?.let { MaterialTheme.colorScheme.colorOf(it.look) } ?: Color.Transparent),
    ) {
        if (isLevelShown) Box(Modifier.width(BAR_WIDTH))
        Column(Modifier.padding(vertical = spacing.lineGap)) {
            if (heading.isNotEmpty()) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LineText(line.text, isWrapped)
        }
    }
}

@Composable
private fun Modifier.touchable(onClick: (() -> Unit)?): Modifier =
    if (onClick == null) {
        semantics(mergeDescendants = true) {}
    } else {
        heightIn(min = TOUCH_HEIGHT).clip(MaterialTheme.shapes.extraSmall).clickable(onClick = onClick)
    }

@Composable
private fun LineText(
    text: String,
    isWrapped: Boolean,
    modifier: Modifier = Modifier,
) {
    Text(
        text = remember(text, isWrapped) { shownText(text, isWrapped) },
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        modifier = if (isWrapped) modifier else modifier.horizontalScroll(rememberScrollState()),
    )
}

private fun Modifier.levelBar(color: Color): Modifier =
    drawBehind {
        val width = BAR_WIDTH.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width, y = 0f),
            size = Size(width = width, height = size.height),
            cornerRadius = CornerRadius(width / 2),
        )
    }

@PreviewLightDark
@Composable
private fun LogLineRowPreview() {
    val time = Instant.parse("2026-12-27T14:30:05.123Z")
    val stream = LogStream(mapOf("level" to "error"))
    DragonEyeTheme(isMotionRemoved = false) {
        Surface {
            LogLineRow(
                line = LogLine(time = time, text = "msg=\"disk full\" device=sda1", stream = stream),
                time = ShownTime(now = time, zone = ZoneOffset.UTC),
                isWrapped = true,
                onClick = {},
                modifier = Modifier.padding(horizontal = MaterialTheme.spacing.screenMargin),
            )
        }
    }
}
