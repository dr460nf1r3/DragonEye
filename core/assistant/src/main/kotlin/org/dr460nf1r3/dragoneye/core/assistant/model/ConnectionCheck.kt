package org.dr460nf1r3.dragoneye.core.assistant.model

import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

public sealed interface ConnectionCheck {
    public data class Works(
        val connection: ModelConnection,
    ) : ConnectionCheck

    public data class Failed(
        val failure: ModelFailure,
    ) : ConnectionCheck
}
