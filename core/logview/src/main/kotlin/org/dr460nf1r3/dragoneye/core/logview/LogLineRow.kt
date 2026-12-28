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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.line.level
import org.dr460nf1r3.dragoneye.core.ui.status.colorOf
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.ShownTime
import org.dr460nf1r3.dragoneye.core.ui.time.moment
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

private val BAR_WIDTH = 4.dp
private val TOUCH_HEIGHT = 48.dp

/**
 * One line of a log: its time, its level as a word and as the colour of the bar, and the start of its text. Without
 * [isWrapped], the text is on one line that scrolls to the side. The place around the row sets the margin at the sides.
 */
@Composable
public fun LogLineRow(
    line: LogLine,
    time: ShownTime,
    isWrapped: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val level = remember(line) { line.level }
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TOUCH_HEIGHT)
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable(onClick = onClick)
                .padding(vertical = spacing.lineGap)
                .levelBar(level?.let { MaterialTheme.colorScheme.colorOf(it.look) } ?: Color.Transparent),
    ) {
        Box(Modifier.width(BAR_WIDTH))
        Column(Modifier.padding(vertical = spacing.lineGap)) {
            Text(
                text = timeAndLevel(time.moment(line.time, ChronoUnit.MILLIS), level),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LineText(line.text, isWrapped)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun timeAndLevel(
    time: String,
    level: LogLevel?,
): String =
    if (level == null) time else stringResource(R.string.logview_time_and_level, time, stringResource(level.title))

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
