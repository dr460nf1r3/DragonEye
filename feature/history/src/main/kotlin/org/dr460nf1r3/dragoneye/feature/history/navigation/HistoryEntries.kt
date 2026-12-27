package org.dr460nf1r3.dragoneye.feature.history.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.history.timeline.HistoryRoute

/** [onOpenAlert] gets an alert that fired when the history was loaded. [onSignIn] signs in to the active profile. */
fun EntryProviderScope<NavKey>.historyEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
    onOpenAlert: (Fingerprint) -> Unit,
) {
    entry<HistoryKey> { key ->
        HistoryRoute(
            key = key,
            onBack = navigator::back,
            onSignIn = onSignIn,
            onOpenAlert = onOpenAlert,
            onOpenHistory = { fingerprint -> navigator.open(HistoryKey(fingerprint.value)) },
        )
    }
}
