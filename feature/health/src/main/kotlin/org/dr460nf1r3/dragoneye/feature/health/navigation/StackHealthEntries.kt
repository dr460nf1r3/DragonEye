package org.dr460nf1r3.dragoneye.feature.health.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.health.stack.StackHealthRoute

/** [onOpenTargets] shows the targets that are down, and [onOpenRules] the rules that fail. */
fun EntryProviderScope<NavKey>.stackHealthEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
    onOpenTargets: () -> Unit,
    onOpenRules: () -> Unit,
) {
    entry<StackHealthKey> {
        StackHealthRoute(
            onBack = navigator::back,
            onSignIn = onSignIn,
            onOpenTargets = onOpenTargets,
            onOpenRules = onOpenRules,
        )
    }
}
