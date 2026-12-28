package org.dr460nf1r3.dragoneye.feature.history.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryRoute

/** [onOpenAlert] gets an alert that fired when the history was loaded. */
fun EntryProviderScope<NavKey>.historyEntries(
    navigator: Navigator,
    common: CommonLinks,
    onOpenAlert: (Fingerprint) -> Unit,
) {
    entry<HistoryKey> { key ->
        HistoryRoute(
            key = key,
            onBack = navigator::back,
            common = common,
            onOpenAlert = onOpenAlert,
            onOpenHistory = { fingerprint -> navigator.open(HistoryKey(fingerprint.value)) },
        )
    }
}
