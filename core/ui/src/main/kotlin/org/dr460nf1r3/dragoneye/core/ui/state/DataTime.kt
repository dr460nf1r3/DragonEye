package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Immutable
import java.time.Instant

/** When the server gave the data of a screen. */
@Immutable
public data class DataTime(
    val readAt: Instant,
    /** True if the newest attempt failed, which makes the data stale at any age. */
    val isOutdated: Boolean = false,
)
