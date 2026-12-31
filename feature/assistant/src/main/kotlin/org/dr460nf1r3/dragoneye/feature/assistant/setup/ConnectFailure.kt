package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Why the assistant is not on. */
internal sealed interface ConnectFailure {
    data class OfServer(
        val failure: ModelFailure,
    ) : ConnectFailure

    data class OfPhone(
        val error: StackError,
    ) : ConnectFailure
}
