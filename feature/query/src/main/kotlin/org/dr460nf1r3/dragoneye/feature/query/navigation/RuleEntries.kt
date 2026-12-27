package org.dr460nf1r3.dragoneye.feature.query.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.navigation.Navigator
import org.dr460nf1r3.dragoneye.feature.query.rule.RulesRoute

/** [onOpenAlerts] gets the matchers of the alerts of one rule. [onSignIn] signs in to the active profile. */
fun EntryProviderScope<NavKey>.ruleEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
    onOpenAlerts: (List<LabelMatcher>) -> Unit,
) {
    entry<RulesKey> { key ->
        RulesRoute(
            key = key,
            onBack = navigator::back,
            onSignIn = onSignIn,
            onOpenConsole = { query -> navigator.open(ConsoleKey(query)) },
            onOpenAlerts = onOpenAlerts,
        )
    }
}
