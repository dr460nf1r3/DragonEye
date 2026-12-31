package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId

internal data class ConnectActions(
    val onBack: () -> Unit = {},
    val onChange: (ConnectionForm) -> Unit = {},
    val onOffer: (ConnectionId) -> Unit = {},
    val onOpenModels: () -> Unit = {},
    val onCheck: () -> Unit = {},
    /** The user answered the question about the local network. */
    val onContinue: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    /** The user closed the warning or the list of the models. */
    val onDismiss: () -> Unit = {},
)
