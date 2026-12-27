package org.dr460nf1r3.dragoneye.feature.query.rule

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.rule.Rule
import org.dr460nf1r3.dragoneye.feature.query.target.listing.ListingActions

internal data class RuleActions(
    val list: ListingActions = ListingActions(),
    val onToggleState: (Rule.State) -> Unit = {},
    val onToggleHealth: (Rule.Health) -> Unit = {},
    val onOpenConsole: (ConsoleQuery) -> Unit = {},
    val onOpenAlerts: (List<LabelMatcher>) -> Unit = {},
)
