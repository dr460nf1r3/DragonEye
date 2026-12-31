package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill

/**
 * The query console. It runs the [query] at once if there is one. A [prefill] has the name for it, and opens the
 * question for the name.
 */
@Serializable
data class ConsoleKey(
    val query: ConsoleQuery? = null,
    val prefill: Prefill<String>? = null,
) : NavKey
