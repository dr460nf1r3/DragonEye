package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The star that the server did not take, so the user can try the same again. */
@Immutable
internal data class RefusedStar(
    val uid: String,
    val isStarred: Boolean,
    val error: StackError,
)
