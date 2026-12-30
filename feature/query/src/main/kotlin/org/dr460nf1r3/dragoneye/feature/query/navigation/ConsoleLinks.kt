package org.dr460nf1r3.dragoneye.feature.query.navigation

import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks

/** The ways from the console to other screens. */
data class ConsoleLinks(
    val common: CommonLinks = CommonLinks(),
    val onOpenLog: () -> Unit = {},
    val onOpenTargets: () -> Unit = {},
    val onOpenRules: () -> Unit = {},
    /** Gets a LogQL query that gives lines, which the log screen shows. */
    val onOpenLogs: (ConsoleQuery) -> Unit = {},
)
