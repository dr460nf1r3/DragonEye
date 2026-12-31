package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection

internal sealed interface ServerCheck {
    /** The [connection] can have another request than the one of the form. */
    data class Works(
        val connection: ModelConnection,
    ) : ServerCheck

    data class Failed(
        val failure: ConnectFailure,
    ) : ServerCheck
}
