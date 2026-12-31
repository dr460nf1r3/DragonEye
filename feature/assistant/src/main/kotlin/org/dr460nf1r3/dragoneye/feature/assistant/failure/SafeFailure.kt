package org.dr460nf1r3.dragoneye.feature.assistant.failure

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

private const val HIDDEN = "…"

/** The failure without the [key]. A server can repeat it in its message, and the client may not notice. */
internal fun ModelFailure.without(key: ApiKey?): ModelFailure {
    val secret = key?.value.orEmpty().ifEmpty { return this }
    val hide = { message: String? -> message?.replace(oldValue = secret, newValue = HIDDEN) }
    return when (this) {
        is ModelFailure.NotFound -> copy(message = hide(message))

        is ModelFailure.Refused -> copy(reason = hide(reason))

        is ModelFailure.Server -> copy(message = hide(message))

        ModelFailure.ConversationTooLong,
        ModelFailure.Interrupted,
        ModelFailure.KeyRefused,
        is ModelFailure.LimitReached,
        ModelFailure.NoTools,
        ModelFailure.Redirected,
        ModelFailure.Unreachable,
        ModelFailure.Unreadable,
        ModelFailure.UntrustedCertificate,
        -> this
    }
}
