package org.dr460nf1r3.dragoneye.core.ui.choice

import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** The rows of a list stand out from the screen and from a sheet, so their segments are visible. */
@Composable
public fun rowColors(): ListItemColors {
    val container = MaterialTheme.colorScheme.surfaceContainer
    return ListItemDefaults.segmentedColors(containerColor = container, disabledContainerColor = container)
}
