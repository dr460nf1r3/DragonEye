package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The reason of a failure without the text of the server, because that text could have a name or an address. */
@Serializable
public enum class ReadProblem {
    SIGNED_OUT,
    UNREACHABLE,

    /** The dashboard, the panel or the data source does not exist now. */
    GONE,

    /**
     * The panel can show a part of a log line or a span, which the app does not store. There is never an old value with
     * it. The stored name is from the time when the rule was only for log lines.
     */
    @SerialName("LOG_LINES")
    CONFIDENTIAL,

    /** The app cannot calculate what the panel shows. There is never an old value with it, because it can be wrong. */
    UNSUPPORTED,
    FAILED,
    ;

    /** True if the same request can work soon without an action of the user. */
    internal val isPassing: Boolean get() = this == UNREACHABLE || this == FAILED
}

internal fun StackError.toProblem(): ReadProblem =
    when (this) {
        StackError.SignedOut, is StackError.RedirectedToLogin -> ReadProblem.SIGNED_OUT

        StackError.Unreachable,
        StackError.AnswerLost,
        StackError.LocalNetworkBlocked,
        StackError.UntrustedCertificate,
        -> ReadProblem.UNREACHABLE

        StackError.NotFound -> ReadProblem.GONE

        is StackError.TransformationsMissing,
        is StackError.RegexRefused,
        is StackError.SeveralValues,
        -> ReadProblem.UNSUPPORTED

        is StackError.Forbidden,
        is StackError.Malformed,
        is StackError.NoResult,
        is StackError.Server,
        StackError.AnswerTooLarge,
        StackError.StorageFailed,
        -> ReadProblem.FAILED
    }
