package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon

/** Without a description, because a text next to it says the same. */
@Composable
internal fun SeverityMark(
    severity: Severity,
    modifier: Modifier = Modifier,
    size: Dp = ButtonDefaults.IconSize,
) {
    val colors = severityColors(severity)
    Box(modifier.size(size).background(color = colors.mark, shape = MaterialTheme.shapes.small)) {
        Icon(
            painter = painterResource(severity.icon),
            contentDescription = null,
            modifier = Modifier.size(size),
            tint = colors.onMark,
        )
    }
}
