package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.console.ConsoleRoute

/** The console and the ways to the other screens of this module. */
fun EntryProviderScope<NavKey>.consoleEntries(
    navigator: Navigator,
    common: CommonLinks,
) {
    val links =
        ConsoleLinks(
            common = common,
            onOpenLog = { navigator.open(QueryLogKey) },
            onOpenTargets = { navigator.open(TargetsKey()) },
            onOpenRules = { navigator.open(RulesKey()) },
        )
    entry<ConsoleKey> { key -> ConsoleRoute(key = key, onBack = navigator::back, links = links) }
}
