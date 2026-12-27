package org.dr460nf1r3.dragoneye.core.model

public sealed interface StackError {
    public data object Unreachable : StackError

    /** Android refuses connections to a private address until the user grants the local network permission. */
    public data object LocalNetworkBlocked : StackError

    public data object UntrustedCertificate : StackError

    /** There is no refresh token that the server accepts, so the user must sign in again. */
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

    /** The answer is not what the API promises. */
    public data class Malformed(
        val detail: String,
    ) : StackError
}
