package org.dr460nf1r3.dragoneye.feature.logs.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsRoute
import org.dr460nf1r3.dragoneye.feature.logs.surrounding.SurroundingRoute

/** [isSignedOut] is for the active profile. */
fun EntryProviderScope<NavKey>.logsEntries(
    navigator: Navigator,
    links: LogsLinks,
    isSignedOut: @Composable () -> Boolean,
) {
    entry<LogsKey> { key -> LogsRoute(key = key, onBack = navigator::back, links = links, isSignedOut = isSignedOut()) }
    entry<SurroundingKey> { key ->
        SurroundingRoute(key = key, onBack = navigator::back, links = links, isSignedOut = isSignedOut())
    }
}
