package org.dr460nf1r3.dragoneye.feature.query.log

import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery

internal data class QueryLogActions(
    val onBack: () -> Unit = {},
    val onShow: (ShownList) -> Unit = {},
    val onOpen: (ConsoleQuery) -> Unit = {},
    val onDelete: (LoggedQuery) -> Unit = {},
    val onDeleteHistory: () -> Unit = {},
    val onUndo: (Deletion) -> Unit = {},
    /** The message about the deletion is gone. */
    val onForget: (Deletion) -> Unit = {},
    /** The message about the deletion that failed is gone. */
    val onForgetRefusal: () -> Unit = {},
)
