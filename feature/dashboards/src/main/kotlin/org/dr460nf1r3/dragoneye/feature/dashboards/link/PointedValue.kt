package org.dr460nf1r3.dragoneye.feature.dashboards.link

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink

/** A value that the user touched, with the links of its field. */
@Immutable
internal data class PointedValue(
    val name: String,
    val text: String,
    val links: List<ResolvedLink>,
)
