package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.target.TargetsRoute

/** [onSignIn] signs in to the active profile. */
fun EntryProviderScope<NavKey>.targetEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
) {
    entry<TargetsKey> { key ->
        TargetsRoute(
            key = key,
            onBack = navigator::back,
            onSignIn = onSignIn,
        )
    }
}
