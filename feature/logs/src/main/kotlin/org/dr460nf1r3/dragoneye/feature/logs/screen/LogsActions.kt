package org.dr460nf1r3.dragoneye.feature.logs.screen

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.core.logs.logql.LineFilterRequest
import org.dr460nf1r3.dragoneye.feature.logs.editor.AskLabels
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks

internal data class LogsActions(
    /** Null for the screen of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
    val links: LogsLinks = LogsLinks(),
    /** Asks Loki for its labels again. */
    val onRetryLink: () -> Unit = {},
    /** Opens the empty builder in place of a link without a query. */
    val onSkipLink: () -> Unit = {},
    val onSwitch: (LogDraft.Mode) -> Unit = {},
    val onBuild: (BuilderQuery) -> Unit = {},
    val onAskLabels: AskLabels = AskLabels { _, _ -> },
    val onShowWindow: (TimeWindow) -> Unit = {},
    val onRun: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onLive: () -> Unit = {},
    /** Repeats the live tail that ended with an error. */
    val onRetryLive: () -> Unit = {},
    /** Says if the user reads the newest line. */
    val onFollow: (Boolean) -> Unit = {},
    val onRefresh: () -> Unit = {},
    /** Opens the query of the editor in the query console. */
    val onOpenNumbers: () -> Unit = {},
    val onLoadOlder: () -> Unit = {},
    val onFilter: (LineFilterRequest) -> Unit = {},
    val onChangeSettings: (change: (LogSettings) -> LogSettings) -> Unit = {},
    val onSave: (name: String) -> Unit = {},
    /** The message about something that the phone kept is gone. */
    val onForgetNotice: () -> Unit = {},
)
