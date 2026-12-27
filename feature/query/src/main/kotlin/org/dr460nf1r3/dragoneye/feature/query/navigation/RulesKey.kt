package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.rule.Rule

/** The rules of the active profile. The [search] and the [health] are the first filter. */
@Serializable
data class RulesKey(
    val search: String = "",
    val health: Rule.Health? = null,
) : NavKey
