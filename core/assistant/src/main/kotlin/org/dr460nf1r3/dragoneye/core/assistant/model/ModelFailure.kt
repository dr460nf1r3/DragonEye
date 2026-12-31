package org.dr460nf1r3.dragoneye.core.assistant.model

import kotlinx.serialization.Serializable

/** Why there is no answer. No failure has the key, the question or a header of the request. */
@Serializable
public sealed interface ModelFailure {
    @Serializable
    public data object KeyRefused : ModelFailure

    /** The address has no such API, or the server does not know the model. */
    @Serializable
    public data class NotFound(
        val message: String?,
    ) : ModelFailure

    @Serializable
    public data class LimitReached(
        val retryAfterSeconds: Long?,
    ) : ModelFailure

    /** The model or its provider does not answer this question. */
    @Serializable
    public data class Refused(
        val reason: String?,
    ) : ModelFailure

    @Serializable
    public data object ConversationTooLong : ModelFailure

    /** The connection broke, or the server gave no sign for too long. */
    @Serializable
    public data object Interrupted : ModelFailure

    @Serializable
    public data object Unreachable : ModelFailure

    @Serializable
    public data object UntrustedCertificate : ModelFailure

    /** The server answers with another address. The key never goes there. */
    @Serializable
    public data object Redirected : ModelFailure

    /** The model answers, but it did not use the tool of the check. */
    @Serializable
    public data object NoTools : ModelFailure

    @Serializable
    public data class Server(
        val status: Int,
        val message: String?,
    ) : ModelFailure

    /** The answer is not what the format promises. */
    @Serializable
    public data object Unreadable : ModelFailure
}
