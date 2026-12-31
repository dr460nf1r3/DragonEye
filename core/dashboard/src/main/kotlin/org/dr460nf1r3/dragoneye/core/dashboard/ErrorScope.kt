package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.model.StackError

/** True if the error is not about one query, so the user must see it once and not a dashboard without data. */
public val StackError.isStackWide: Boolean
    get() =
        when (this) {
            StackError.Unreachable,
            is StackError.NoNetwork,
            StackError.LocalNetworkBlocked,
            StackError.UntrustedCertificate,
            StackError.SignedOut,
            StackError.StorageFailed,
            is StackError.RedirectedToLogin,
            -> true

            StackError.AlreadyRequested,
            StackError.AnswerLost,
            StackError.NotFound,
            is StackError.Forbidden,
            is StackError.Server,
            is StackError.NoResult,
            StackError.AnswerTooLarge,
            is StackError.Malformed,
            -> false
        }
