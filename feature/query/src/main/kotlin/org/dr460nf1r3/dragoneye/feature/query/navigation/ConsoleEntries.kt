package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.console.ConsoleRoute

/** The console and the way to its log. [onSignIn] signs in to the active profile. */
fun EntryProviderScope<NavKey>.consoleEntries(
    navigator: Navigator,
    onOpenSettings: () -> Unit,
    onSignIn: () -> Unit,
) {
    entry<ConsoleKey> { key ->
        ConsoleRoute(
            key = key,
            onBack = navigator::back,
            onOpenSettings = onOpenSettings,
            onSignIn = onSignIn,
            onOpenLog = { navigator.open(QueryLogKey) },
        )
    }
}
