package org.dr460nf1r3.dragoneye.feature.assistant.failure

import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

/** Each kind of failure once. A `when` in the app does not compile without a new kind, so it is easy to find here. */
internal fun failures(message: String?): List<ModelFailure> =
    listOf(
        ModelFailure.KeyRefused,
        ModelFailure.NotFound(message),
        ModelFailure.LimitReached(retryAfterSeconds = 90),
        ModelFailure.Refused(message),
        ModelFailure.ConversationTooLong,
        ModelFailure.Interrupted,
        ModelFailure.Unreachable,
        ModelFailure.UntrustedCertificate,
        ModelFailure.Redirected,
        ModelFailure.NoTools,
        ModelFailure.Server(status = 503, message),
        ModelFailure.Unreadable,
    )
