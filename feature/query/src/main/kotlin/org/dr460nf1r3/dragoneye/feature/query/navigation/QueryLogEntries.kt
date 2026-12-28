package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.log.QueryLogRoute

/** [onOpenLogs] gets a LogQL query of the log, which the console cannot run. */
fun EntryProviderScope<NavKey>.queryLogEntries(
    navigator: Navigator,
    onOpenLogs: (expression: String) -> Unit,
) {
    entry<QueryLogKey> { QueryLogRoute(navigator, onOpenLogs) }
}
