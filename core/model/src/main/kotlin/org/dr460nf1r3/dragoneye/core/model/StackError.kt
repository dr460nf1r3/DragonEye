package org.dr460nf1r3.dragoneye.core.model

public sealed interface StackError {
    public data object Unreachable : StackError

    /** The phone itself has no usable network, for the [reason]. No request reached a server. */
    public data class NoNetwork(
        val reason: NetworkState,
    ) : StackError

    /**
     * A write left the phone and has no answer, so nobody knows if the server made the change. Only the next read of
     * the state tells it. A read never has this error, because a read without an answer is [Unreachable].
     */
    public data object AnswerLost : StackError

    /** The same change is on its way, or it was sent before. The app sent nothing. */
    public data object AlreadyRequested : StackError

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

    /** The app has the data, but it cannot apply the transformation with this [id] of Grafana. */
    public data class TransformationFailed(
        val id: String,
        val reason: String?,
    ) : NoResult

    /** A transformation gives more rows than this device can hold. */
    public data class TooManyRows(
        val limit: Int,
    ) : NoResult

    /** The app does not have the transformations with these [ids], and a result without them would be wrong. */
    public data class TransformationsMissing(
        val ids: List<String>,
    ) : NoResult

    /** The app cannot write the values of this [variable] in the language of the data source. */
    public data class SeveralValues(
        val variable: String,
    ) : NoResult

    /** An error of the app stopped the calculation of the result. The log has its type. */
    public data object CalculationFailed : NoResult

    /** A panel shows the result of another panel, which has none. */
    public data class SharedResultMissing(
        val reason: Reason,
    ) : NoResult {
        public enum class Reason { NO_PANEL, CIRCLE, TOO_MANY }
    }

    /** This device cannot write a file, for example because it has no free storage. */
    public data object StorageFailed : StackError

    /** The memory of a phone has no place for an answer of this size. The app does not read it to the end. */
    public data object AnswerTooLarge : StackError

    /** The answer is not what the API promises. */
    public data class Malformed(
        val detail: String,
    ) : StackError
}
