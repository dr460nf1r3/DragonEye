package org.dr460nf1r3.dragoneye.core.model

public sealed interface StackError {
    public data object Unreachable : StackError

    /**
     * A write left the phone and has no answer, so nobody knows if the server made the change. Only the next read of
     * the state tells it. A read never has this error, because a read without an answer is [Unreachable].
     */
    public data object AnswerLost : StackError

    /** Android refuses connections to a private address until the user grants the local network permission. */
    public data object LocalNetworkBlocked : StackError

    public data object UntrustedCertificate : StackError

    /** The profile has no login that the server accepts, so the user must sign in again. */
    public data object SignedOut : StackError

    /** A reverse proxy with forward-auth is in front of [host], so the token never reaches the service. */
    public data class RedirectedToLogin(
        val host: String,
    ) : StackError

    public data class Forbidden(
        val reason: String?,
    ) : StackError

    public data object NotFound : StackError

    public data class Server(
        val status: Int,
        val message: String?,
    ) : StackError

    /** The stack works, but the panel has no result that the app can show. */
    public sealed interface NoResult : StackError

    /** The server runs, but it cannot calculate this query. The [message] says what is wrong with the query. */
    public data class QueryFailed(
        val message: String,
    ) : NoResult

    /** The app did not send a query, because a value that the dashboard does not offer could change its structure. */
    public data class ValueRefused(
        val variables: Set<String>,
    ) : NoResult

    /** The [variables] use each other, so the first one has no value for the last one. */
    public data class VariableCycle(
        val variables: List<String>,
    ) : NoResult

    /** The variables use each other, so their values make a text too long for the memory of the device. */
    public data object TextTooLong : NoResult

    /** The regular expression [expression] takes too long, or the app cannot read it. */
    public data class RegexRefused(
        val expression: String,
        val isSlow: Boolean,
    ) : NoResult

    /** This device cannot write a file, for example because it has no free storage. */
    public data object StorageFailed : StackError

    /** The answer is not what the API promises. */
    public data class Malformed(
        val detail: String,
    ) : StackError
}
