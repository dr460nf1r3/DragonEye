package org.dr460nf1r3.dragoneye.feature.alerts.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

private const val LARGEST_SIDE_BY_SIDE = 1.3f

/** With a larger font, three words do not fit next to each other on a phone. */
internal val isFontLarge: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalDensity.current.fontScale > LARGEST_SIDE_BY_SIDE
