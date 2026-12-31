package org.dr460nf1r3.dragoneye.data.assistant

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelTrust
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelEvent
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelMessage
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelRequest
import org.junit.Assert.assertEquals
import org.junit.rules.ExternalResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val KEY = "model-secret" // trufflehog:ignore
internal val QUESTION = ModelMessage.User("Why is the disk full?")

/** A model server with a certificate that only the user installed. */
internal class ModelServerRule : ExternalResource() {
    val server = MockWebServer()
    private val certificate = HeldCertificate.Builder().addSubjectAlternativeName("localhost").build()
    private val user = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
    private val system = HandshakeCertificates.Builder().addPlatformTrustedCertificates().build()
    val client = clientWith(silence = 10.seconds)
    val address: String get() = "https://localhost:${server.port}"

    fun clientWith(silence: Duration): HttpModelClient =
        HttpModelClient(ModelTrust { if (it) user.trustManager else system.trustManager }, silence)

    override fun before() {
        val identity = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        server.useHttps(identity.sslSocketFactory())
        server.start()
    }

    override fun after() {
        server.close()
    }

    fun connection(
        format: ApiFormat,
        address: String = this.address,
    ) = ModelConnection(
        id = ConnectionId("one"),
        format = format,
        address = address,
        model = "small",
        key = ApiKey(KEY),
        areUserCertificatesTrusted = true,
    )

    fun request(
        format: ApiFormat,
        messages: List<ModelMessage> = listOf(QUESTION),
    ) = ModelRequest(connection = connection(format), prompt = "Be short.", tools = emptyList(), messages = messages)

    fun eventsOf(
        request: ModelRequest,
        answer: MockResponse,
    ): List<ModelEvent> {
        server.enqueue(answer)
        return runBlocking { client.answer(request).toList() }
    }

    /** The only event of an answer that fails before its first text. */
    fun failureOf(
        format: ApiFormat,
        answer: MockResponse,
    ): ModelFailure = (eventsOf(request(format), answer).single() as ModelEvent.Failed).failure

    fun takeBody(): JsonObject = checkNotNull(server.takeRequest().text().toJsonObject())
}

internal fun RecordedRequest.text(): String = checkNotNull(body).utf8()

/** The text of a stream as the server writes it, with one line of data for each event. */
internal fun streamOf(vararg events: String): MockResponse =
    MockResponse
        .Builder()
        .addHeader(name = "Content-Type", value = "text/event-stream")
        .body(events.joinToString("") { "data: $it\n\n" })
        .build()

internal fun List<ModelEvent>.finished(): ModelEvent.Finished {
    val last = last() as ModelEvent.Finished
    val pieces = filterIsInstance<ModelEvent.TextAdded>().joinToString("") { it.text }
    assertEquals("the pieces and the whole text differ", last.answer.text, pieces)
    return last
}
