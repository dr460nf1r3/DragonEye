package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

/** The query console. It runs the [query] at once if there is one. */
@Serializable
data class ConsoleKey(
    val query: ConsoleQuery? = null,
) : NavKey
