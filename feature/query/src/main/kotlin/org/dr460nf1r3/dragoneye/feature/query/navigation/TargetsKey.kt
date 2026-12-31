package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.target.ScrapeTarget

/** The targets of the active profile. The [health] and the [search] are the first filter. */
@Serializable
data class TargetsKey(
    val health: ScrapeTarget.Health? = null,
    val search: String = "",
) : NavKey
