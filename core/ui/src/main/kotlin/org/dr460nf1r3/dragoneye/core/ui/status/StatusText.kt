package org.dr460nf1r3.dragoneye.core.ui.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/** A short [text] after the mark of its [severity], for a place without space for a card. */
@Composable
public fun StatusText(
    severity: Severity,
    text: String,
    style: TextStyle,
    markSize: Dp,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.iconGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        StatusMark(severity, contentDescription = null, size = markSize)
        Text(text = text, color = color, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}
