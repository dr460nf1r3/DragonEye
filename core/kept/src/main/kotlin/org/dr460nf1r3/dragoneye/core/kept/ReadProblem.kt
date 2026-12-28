package org.dr460nf1r3.dragoneye.core.kept

import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOutage

/** The reason of a failure without the text of the server, because that text could have a name or an address. */
public enum class ReadProblem {
    SIGNED_OUT,
    UNREACHABLE,

    /** The dashboard, the panel or the data source does not exist now. */
    GONE,

    /** The panel can show other data than metrics, which the app does not store, so there is never an old value. */
    CONFIDENTIAL,
    FAILED,
    ;

    /** True if the same request can work soon without an action of the user. */
    public val isPassing: Boolean get() = this == UNREACHABLE || this == FAILED
}

public fun StackError.toProblem(): ReadProblem = if (isOutage) ReadProblem.UNREACHABLE else reason()

private fun StackError.reason(): ReadProblem =
    when (this) {
        StackError.SignedOut, is StackError.RedirectedToLogin -> ReadProblem.SIGNED_OUT

        StackError.Unreachable,
        is StackError.NoNetwork,
        StackError.AnswerLost,
        StackError.LocalNetworkBlocked,
        StackError.UntrustedCertificate,
        -> ReadProblem.UNREACHABLE

        StackError.NotFound -> ReadProblem.GONE

        is StackError.Forbidden,
        is StackError.Malformed,
        is StackError.QueryFailed,
        is StackError.Server,
        StackError.AnswerTooLarge,
        StackError.StorageFailed,
        -> ReadProblem.FAILED
    }
