package org.dr460nf1r3.dragoneye.feature.query.target.listing

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.core.ui.status.containerOf

/** Only a row that needs attention has a strong colour. */
@Composable
internal fun rowColors(mark: Severity): ListItemColors {
    if (mark != Severity.CRITICAL) {
        return ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    }
    val (color, onColor) = MaterialTheme.colorScheme.containerOf(mark)
    return ListItemDefaults.segmentedColors(
        containerColor = color,
        contentColor = onColor,
        supportingContentColor = onColor,
        trailingContentColor = onColor,
    )
}
