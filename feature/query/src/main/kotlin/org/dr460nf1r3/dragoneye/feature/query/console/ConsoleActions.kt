package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleLinks

internal data class ConsoleActions(
    /** Null for the console of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
    val links: ConsoleLinks = ConsoleLinks(),
    val onRun: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onShowLanguage: (QueryLanguage) -> Unit = {},
    val onShowMode: (ConsoleQuery.Mode) -> Unit = {},
    val onShowWindow: (TimeWindow) -> Unit = {},
    val onMeasure: (width: Int) -> Unit = {},
    val onSuggest: () -> Unit = {},
    val onCloseSuggestions: () -> Unit = {},
    val onTake: (Completion) -> Unit = {},
    val onSave: (name: String) -> Unit = {},
    /** The message about the last query that was kept is gone. */
    val onForgetNotice: () -> Unit = {},
)
