package org.dr460nf1r3.dragoneye.feature.assistant.overview

import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice

internal data class AssistantActions(
    val onBack: () -> Unit = {},
    val onEditConnection: (ConnectionId) -> Unit = {},
    val onTurnOff: () -> Unit = {},
    val onDeleteConnection: () -> Unit = {},
    val onChooseAccess: (Access) -> Unit = {},
    val onInvestigate: (InvestigationChoice) -> Unit = {},
    val onOpenNotifications: () -> Unit = {},
    val onEditInstructions: () -> Unit = {},
    val onKeepChats: (Boolean) -> Unit = {},
    val onDeleteChats: () -> Unit = {},
    val onForgetNotice: () -> Unit = {},
)
