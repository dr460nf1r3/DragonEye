package org.dr460nf1r3.dragoneye.feature.logs.screen

import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.feature.logs.detail.LineFilterRequest
import org.dr460nf1r3.dragoneye.feature.logs.editor.AskLabels
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsLinks

internal data class LogsActions(
    /** Null for the screen of the navigation bar, which has no screen before it. */
    val onBack: (() -> Unit)? = null,
    val links: LogsLinks = LogsLinks(),
    val onSwitch: (LogDraft.Mode) -> Unit = {},
    val onBuild: (BuilderQuery) -> Unit = {},
    val onAskLabels: AskLabels = AskLabels { _, _ -> },
    val onShowWindow: (TimeWindow) -> Unit = {},
    val onRun: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onLoadOlder: () -> Unit = {},
    val onFilter: (LineFilterRequest) -> Unit = {},
    val onChangeSettings: (LogSettings) -> Unit = {},
    val onSave: (name: String) -> Unit = {},
    /** The message about something that the phone kept is gone. */
    val onForgetNotice: () -> Unit = {},
)
