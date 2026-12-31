package org.dr460nf1r3.dragoneye.core.model

// A reverse proxy gives these states when it runs and the service behind it does not.
private val GATEWAY_ERRORS = 502..504

private val CLIENT_ERRORS = 400..499
private const val TOO_MANY_REQUESTS = 429

/** True if the stack does not run or the phone has no connection, so the same request can work later. */
public val StackError.isOutage: Boolean
    get() {
        val isStackDown = this is StackError.Server && status in GATEWAY_ERRORS
        return isStackDown || this == StackError.Unreachable || this is StackError.NoNetwork
    }

/** True if no user is known, or if this user must not see the data. An earlier value of it must not be shown then. */
public val StackError.isRefusal: Boolean
    get() = this == StackError.SignedOut || isDenial

/** True if the server knows the user and gives this user nothing, so the phone must not keep an earlier value. */
public val StackError.isDenial: Boolean
    get() = this is StackError.Forbidden || this == StackError.NotFound

/**
 * True if an earlier value of the same request must go, because the user must not see it or because the app cannot
 * calculate the panel, so a value from before can be wrong.
 */
public val StackError.isEndOfEarlierValue: Boolean
    get() = isDenial || toProblem() == ReadProblem.UNSUPPORTED

/** True if the server works and only this request is wrong or not permitted, so the next one can have an answer. */
public val StackError.isOfOneRequest: Boolean
    get() =
        when (this) {
            is StackError.Server -> status in CLIENT_ERRORS && status != TOO_MANY_REQUESTS

            StackError.AlreadyRequested,
            StackError.AnswerTooLarge,
            StackError.NotFound,
            is StackError.Forbidden,
            is StackError.Malformed,
            is StackError.NoResult,
            -> true

            StackError.AnswerLost,
            StackError.LocalNetworkBlocked,
            is StackError.NoNetwork,
            is StackError.RedirectedToLogin,
            StackError.SignedOut,
            StackError.StorageFailed,
            StackError.Unreachable,
            StackError.UntrustedCertificate,
            -> false
        }
