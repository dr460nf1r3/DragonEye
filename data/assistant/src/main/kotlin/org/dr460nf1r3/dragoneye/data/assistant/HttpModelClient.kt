package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Response
import okhttp3.coroutines.executeAsync
import okio.BufferedSource
import okio.buffer
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

private const val LARGEST_STREAM = 16L * 1_048_576
private const val LARGEST_LIST = 4L * 1_048_576
private const val LARGEST_ERROR = 65_536L
private const val LIST_SECONDS = 30L

/** Asks the server of a connection. It has no logger, because a request and an answer are private. */
internal class HttpModelClient(
    trust: ModelTrust,
    silence: Duration = 5.minutes,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ModelClient {
    private val connector = ModelConnector(trust, silence)

    override fun answer(request: ModelRequest): Flow<ModelEvent> {
        val endpoint = Endpoint(request.connection)
        val events = endpoint.failure?.let { flowOf(ModelEvent.Failed(it)) } ?: exchange(endpoint, request)
        return events.map { event ->
            if (event is ModelEvent.Failed) ModelEvent.Failed(event.failure.without(request.connection.key)) else event
        }
    }

    // The reading blocks its thread, and only the end of the call can stop it.
    private fun exchange(
        endpoint: Endpoint,
        request: ModelRequest,
    ): Flow<ModelEvent> =
        callbackFlow<ModelEvent> {
            val call = connector.callOf(request.connection, endpoint.answer(request))
            launch {
                try {
                    call.executeAsync().use { response ->
                        if (response.isSuccessful) {
                            response.readWithin(LARGEST_STREAM) { source ->
                                source.modelEvents(endpoint.reader()).forEach { send(it) }
                            }
                        } else {
                            send(ModelEvent.Failed(response.toFailure()))
                        }
                    }
                } catch (exception: IOException) {
                    send(ModelEvent.Failed(call.failureOf(exception)))
                }
                close()
            }
            awaitClose { call.cancel() }
        }.flowOn(dispatcher)

    override suspend fun models(connection: ModelConnection): ModelList {
        val endpoint = Endpoint(connection)
        val result =
            endpoint.failure?.let(ModelList::Failed) ?: withContext(dispatcher) {
                val call = connector.callOf(connection, endpoint.models())
                call.timeout().timeout(LIST_SECONDS, TimeUnit.SECONDS)
                try {
                    call.executeAsync().use(::listOf)
                } catch (exception: IOException) {
                    ModelList.Failed(call.failureOf(exception))
                }
            }
        return if (result is ModelList.Failed) ModelList.Failed(result.failure.without(connection.key)) else result
    }

    private fun listOf(response: Response): ModelList {
        if (!response.isSuccessful) return ModelList.Failed(response.toFailure())
        val answer = response.readWithin(LARGEST_LIST, BufferedSource::readUtf8).toJsonObject()
        return if (answer == null || "data" !in answer) {
            ModelList.Failed(ModelFailure.Unreadable)
        } else {
            ModelList.Known(answer.children("data").mapNotNull { it.text("id")?.ifBlank { null } }.distinct())
        }
    }

    override suspend fun check(connection: ModelConnection): ConnectionCheck =
        checkedConnection(connection) { answer(it).last() }

    private inline fun <T> Response.readWithin(
        bytes: Long,
        read: (BufferedSource) -> T,
    ): T = body.source().use { all -> LimitedSource(all, bytes).buffer().use(read) }

    private fun Response.toFailure(): ModelFailure {
        val text =
            try {
                readWithin(LARGEST_ERROR, BufferedSource::readUtf8)
            } catch (_: IOException) {
                ""
            }
        val retryAfter = header("Retry-After")?.toLongOrNull()?.takeIf { it >= 0 }
        return serverErrorOf(text.toJsonObject()).toFailure(answer = code, retryAfterSeconds = retryAfter)
    }
}
