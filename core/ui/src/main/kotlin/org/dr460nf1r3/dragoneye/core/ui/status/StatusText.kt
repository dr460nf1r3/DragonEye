package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A short [text] with the mark of its [severity] at its first line, for a place without space for a card. */
@Composable
public fun StatusText(
    severity: Severity,
    text: String,
    style: TextStyle,
    markSize: Dp,
    modifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    val middle = with(LocalDensity.current) { style.lineHeight.roundToPx() / 2 }
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap), modifier = modifier) {
        StatusMark(
            severity = severity,
            contentDescription = null,
            modifier = Modifier.alignBy { it.measuredHeight / 2 },
            size = markSize,
        )
        Text(
            text = text,
            modifier = textModifier.alignBy { middle },
            color = color,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
            style = style,
        )
    }
}
