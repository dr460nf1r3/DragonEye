package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.compose.runtime.Immutable
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.ScreenContent

/** The query in the editor of the console. The result can be from another one. */
@Immutable
data class ShownQuery(
    val query: ConsoleQuery,
) : ScreenContent
