package org.dr460nf1r3.dragoneye.data.github

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.coroutines.executeAsync
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseAnswer
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.limitedChangelog
import java.io.IOException
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val PROJECT = "dr460nf1r3/dragoneye"
private const val MAX_BYTES = 1_048_576L
private const val HTTP_TOO_MANY_REQUESTS = 429
internal val LATEST_RELEASE: HttpUrl = "https://api.github.com/repos/$PROJECT/releases/latest".toHttpUrl()

/**
 * Asks GitHub without anything about the user, the phone or the installed version. The client is a new one, so no
 * profile shares its certificates or its connections with this request.
 */
internal class GithubReleases(
    private val address: HttpUrl = LATEST_RELEASE,
    timeout: Duration = 30.seconds,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ReleaseSource {
    private val client by lazy {
        OkHttpClient
            .Builder()
            .followRedirects(false)
            .callTimeout(timeout)
            .build()
    }
    private val format = Json { ignoreUnknownKeys = true }

    override suspend fun latest(): ReleaseAnswer =
        withContext(dispatcher) {
            try {
                client.newCall(request()).executeAsync().use(::answerOf)
            } catch (_: IOException) {
                ReleaseAnswer.Failed(CheckFailure.UNREACHABLE)
            }
        }

    override fun pageOf(version: ReleaseVersion): String = "https://github.com/$PROJECT/releases/tag/$version"

    private fun request(): Request =
        Request
            .Builder()
            .url(address)
            .header(name = "Accept", value = "application/vnd.github+json")
            .header(name = "X-GitHub-Api-Version", value = "2026-03-10")
            .header(name = "User-Agent", value = "DragonEye")
            .build()

    private fun answerOf(response: Response): ReleaseAnswer {
        val release = if (response.isSuccessful) response.textWithinLimit()?.let(::releaseOf) else null
        return if (release == null) {
            ReleaseAnswer.Failed(failureOf(response.code))
        } else {
            ReleaseAnswer.Found(release)
        }
    }

    private fun failureOf(status: Int): CheckFailure =
        when (status) {
            HTTP_FORBIDDEN, HTTP_TOO_MANY_REQUESTS -> CheckFailure.LIMIT_REACHED
            HTTP_NOT_FOUND -> CheckFailure.NO_RELEASE
            else -> CheckFailure.UNREADABLE
        }

    private fun Response.textWithinLimit(): String? =
        body.source().use { source -> if (source.request(MAX_BYTES + 1)) null else source.readUtf8() }

    private fun releaseOf(text: String): Release? {
        val answer =
            try {
                format.decodeFromString<LatestRelease>(text)
            } catch (_: SerializationException) {
                null
            }
        val version = ReleaseVersion.parse(answer?.version.orEmpty()) ?: return null
        return Release(version, limitedChangelog(answer?.changes.orEmpty()))
    }
}
