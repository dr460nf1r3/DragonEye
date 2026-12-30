package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import org.dr460nf1r3.dragoneye.core.look.MARK_ICON_SHARE
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.dr460nf1r3.dragoneye.core.look.shape

/** Without a description, because a text next to it says the same. */
@Composable
internal fun SeverityMark(
    severity: Severity,
    modifier: Modifier = Modifier,
    size: Dp = ButtonDefaults.IconSize,
) {
    val colors = severityColors(severity)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(severity.shape),
            contentDescription = null,
            modifier = Modifier.size(size),
            tint = colors.mark,
        )
        Icon(
            painter = painterResource(severity.icon),
            contentDescription = null,
            modifier = Modifier.size(size * MARK_ICON_SHARE),
            tint = colors.onMark,
        )
    }
}
