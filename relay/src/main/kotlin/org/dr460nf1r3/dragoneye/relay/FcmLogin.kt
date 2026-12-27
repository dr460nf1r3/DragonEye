package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.net.URLEncoder
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Keeps one access token for all devices, only in the memory. */
internal class FcmLogin(
    private val account: FcmServiceAccount,
    private val client: GoogleClient,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val mutex = Mutex()
    private var current: Answer.Access? = null

    /** Gets a new token only if the last one ends soon or is the one that FCM [refused]. */
    suspend fun access(refused: Answer.Access? = null): Answer =
        mutex.withLock {
            current?.takeIf { it !== refused && clock.instant() < it.renewal }
                ?: request().also { current = it as? Answer.Access }
        }

    private suspend fun request(): Answer {
        val now = clock.instant()
        val assertion = URLEncoder.encode(account.assertion(now), Charsets.UTF_8)
        val response =
            client.post(
                address = account.tokenUri,
                body = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=$assertion",
                headers = mapOf("Content-Type" to "application/x-www-form-urlencoded"),
            )
        return when (val result = response.toPushResult()) {
            is PushResult.Delivered -> accessOf(response.body(), now) ?: Answer.Failure(PushResult.Later(after = null))
            is PushResult.Later -> Answer.Failure(result)
            is PushResult.Gone, is PushResult.Refused -> refusal(response.statusCode())
        }
    }

    private fun refusal(status: Int): Answer {
        logger.warn("Google gives no access to the FCM service account, status $status. Check its key and the clock.")
        return Answer.Failure(PushResult.Refused(status))
    }

    private fun accessOf(
        body: String,
        now: Instant,
    ): Answer.Access? =
        try {
            JSON.decodeFromString<Content>(body).toAccess(now)
        } catch (_: IllegalArgumentException) {
            null
        }

    sealed interface Answer {
        /** It is not a data class, so its text does not have the [value]. */
        class Access(
            val value: String,
            val renewal: Instant,
        ) : Answer

        class Failure(
            val result: PushResult,
        ) : Answer
    }

    @Serializable
    private class Content(
        @SerialName("access_token") private val value: String,
        @SerialName("expires_in") private val seconds: Int,
    ) {
        /** Null for a value that is not in the form of RFC 6750. The HTTP client would quote it in an error. */
        fun toAccess(now: Instant): Answer.Access? =
            if (BEARER.matches(value)) {
                Answer.Access(value = value, renewal = now + Duration.ofSeconds(seconds.toLong()) - RESERVE)
            } else {
                null
            }
    }

    private companion object {
        val RESERVE: Duration = Duration.ofMinutes(5)
        val BEARER = Regex("[A-Za-z0-9._~+/-]+=*")
        val JSON = Json { ignoreUnknownKeys = true }
    }
}
