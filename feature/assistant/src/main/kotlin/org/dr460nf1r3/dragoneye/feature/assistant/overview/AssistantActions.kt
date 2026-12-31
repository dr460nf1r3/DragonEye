package org.dr460nf1r3.dragoneye.feature.assistant.overview

import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId

internal data class AssistantActions(
    val onBack: () -> Unit = {},
    val onEditConnection: (ConnectionId) -> Unit = {},
    val onTurnOff: () -> Unit = {},
    val onDeleteConnection: () -> Unit = {},
    val onChooseAccess: (Access) -> Unit = {},
    val onEditInstructions: () -> Unit = {},
    val onKeepChats: (Boolean) -> Unit = {},
    val onDeleteChats: () -> Unit = {},
    val onForgetNotice: () -> Unit = {},
)
