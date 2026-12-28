package org.dr460nf1r3.dragoneye.feature.logs.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsRoute

fun EntryProviderScope<NavKey>.logsEntries(
    navigator: Navigator,
    links: LogsLinks,
) {
    entry<LogsKey> { key -> LogsRoute(key = key, onBack = navigator::back, links = links) }
}
