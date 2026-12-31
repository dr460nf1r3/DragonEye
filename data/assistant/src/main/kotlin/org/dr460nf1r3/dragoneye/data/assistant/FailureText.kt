package org.dr460nf1r3.dragoneye.data.assistant

import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

private const val LONGEST_TEXT = 300

/** The user reads the text of the server. It can quote the request, so the [key] goes and only the start stays. */
internal fun ModelFailure.without(key: ApiKey?): ModelFailure =
    when (this) {
        is ModelFailure.NotFound -> copy(message = message.without(key))

        is ModelFailure.Refused -> copy(reason = reason.without(key))

        is ModelFailure.Server -> copy(message = message.without(key))

        is ModelFailure.LimitReached, ModelFailure.KeyRefused, ModelFailure.ConversationTooLong,
        ModelFailure.Interrupted, ModelFailure.Unreachable, ModelFailure.UntrustedCertificate,
        ModelFailure.Redirected, ModelFailure.NoTools, ModelFailure.Unreadable,
        -> this
    }

private fun String?.without(key: ApiKey?): String? {
    val secret = key?.value.orEmpty()
    val open = if (secret.isEmpty()) orEmpty() else orEmpty().replace(oldValue = secret, newValue = "…")
    val line = open.map { if (it.isISOControl()) ' ' else it }.joinToString("")
    return line.trim().take(LONGEST_TEXT).ifEmpty { null }
}
