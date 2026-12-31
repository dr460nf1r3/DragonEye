package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure

private const val BAD_REQUEST = 400
private const val UNAUTHORIZED = 401
private const val FORBIDDEN = 403
private const val NOT_FOUND = 404
private const val TOO_LARGE = 413
private const val TOO_MANY_REQUESTS = 429
private const val INTERNAL_ERROR = 500
private const val TIMEOUT = 504
private const val OVERLOADED = 529
private val REDIRECTS = 300..399
private val ERRORS = BAD_REQUEST..599L

// A stream has already answered with 200 when an error comes, so only the name of the error tells its kind.
private val STATUS_OF_NAME =
    mapOf(
        "invalid_request_error" to BAD_REQUEST,
        "invalid_prompt" to BAD_REQUEST,
        "authentication_error" to UNAUTHORIZED,
        "invalid_api_key" to UNAUTHORIZED,
        "permission_error" to FORBIDDEN,
        "not_found_error" to NOT_FOUND,
        "model_not_found" to NOT_FOUND,
        "request_too_large" to TOO_LARGE,
        "context_length_exceeded" to TOO_LARGE,
        "exceed_context_size_error" to TOO_LARGE,
        "rate_limit_error" to TOO_MANY_REQUESTS,
        "rate_limit_exceeded" to TOO_MANY_REQUESTS,
        "insufficient_quota" to TOO_MANY_REQUESTS,
        "timeout_error" to TIMEOUT,
        "overloaded_error" to OVERLOADED,
    )

// Anthropic and many compatible servers have no name for this error, so its text is the only sign.
private val TOO_LONG = listOf("prompt is too long", "context length", "context window", "context size")

/** What a server says about its failure. Each format has other names for the same parts. */
internal data class ServerError(
    val names: List<String>,
    val status: Int?,
    val message: String?,
)

/** The [answer] can be anything, for example the page of a proxy. */
internal fun serverErrorOf(answer: JsonObject?): ServerError {
    val error = answer?.child("error") ?: answer
    return ServerError(
        names = listOfNotNull(error?.text("code"), error?.text("type")),
        status = error?.number("code")?.takeIf { it in ERRORS }?.toInt(),
        message = listOf("message", "error", "detail").firstNotNullOfOrNull { error?.text(it) },
    )
}

/** The status of the [answer] counts more than the one that the error has. */
internal fun ServerError.toFailure(
    answer: Int? = null,
    retryAfterSeconds: Long? = null,
): ModelFailure {
    val named = names.firstNotNullOfOrNull(STATUS_OF_NAME::get)
    return when (val kind = answer ?: status ?: named ?: INTERNAL_ERROR) {
        in REDIRECTS -> ModelFailure.Redirected
        UNAUTHORIZED, FORBIDDEN -> ModelFailure.KeyRefused
        NOT_FOUND -> ModelFailure.NotFound(message)
        TOO_MANY_REQUESTS -> ModelFailure.LimitReached(retryAfterSeconds)
        else -> if (isTooLong(kind, named)) ModelFailure.ConversationTooLong else ModelFailure.Server(kind, message)
    }
}

private fun ServerError.isTooLong(
    kind: Int,
    named: Int?,
): Boolean {
    val isNamed = kind < INTERNAL_ERROR && TOO_LONG.any { message.orEmpty().contains(it, ignoreCase = true) }
    return TOO_LARGE in setOf(kind, named) || isNamed
}
