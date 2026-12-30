package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.log.QueryLogRoute

/**
 * [onOpenLogs] gets a LogQL query for lines, which the console cannot show. [isSignedOut] is for the active profile.
 */
fun EntryProviderScope<NavKey>.queryLogEntries(
    navigator: Navigator,
    onOpenLogs: (expression: String) -> Unit,
    onSignIn: () -> Unit,
    isSignedOut: @Composable () -> Boolean,
) {
    entry<QueryLogKey> {
        QueryLogRoute(navigator = navigator, onOpenLogs = onOpenLogs, onSignIn = onSignIn, isSignedOut = isSignedOut())
    }
}
