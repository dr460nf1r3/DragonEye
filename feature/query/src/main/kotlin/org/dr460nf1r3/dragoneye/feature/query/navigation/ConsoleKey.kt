package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.QueryScreenKey

/** The query console. It runs the [query] at once if there is one. */
@Serializable
data class ConsoleKey(
    val query: ConsoleQuery? = null,
) : QueryScreenKey {
    override val empty: NavKey get() = ConsoleKey()
}
