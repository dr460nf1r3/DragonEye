package org.dr460nf1r3.dragoneye.feature.query.log

internal data class QueryLogActions(
    val onBack: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onShow: (ShownList) -> Unit = {},
    val onOpen: (LoggedQuery) -> Unit = {},
    val onDelete: (LoggedQuery) -> Unit = {},
    val onDeleteHistory: () -> Unit = {},
    val onUndo: (Deletion) -> Unit = {},
    /** The message about the deletion is gone. */
    val onForget: (Deletion) -> Unit = {},
    /** The message about the deletion that failed is gone. */
    val onForgetRefusal: () -> Unit = {},
)
