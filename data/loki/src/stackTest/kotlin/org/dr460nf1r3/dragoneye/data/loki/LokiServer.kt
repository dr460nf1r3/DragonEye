package org.dr460nf1r3.dragoneye.data.loki

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogServer
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackStream
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import java.time.Clock
import java.time.Instant

/** The Loki of the test stack. A Viewer reads its lines, because this role has the fewest rights. */
object LokiServer : LogServer {
    override val source: LogSource = ProxyLogSource(StackHttp(StackUser.VIEWER), StackStream(), ParserThreads())
    override val profile: Profile = TestStack.profile
    override val uid = "loki"

    /** The default of Loki. */
    override val maximum = 5_000
    override val now: Instant get() = Clock.systemUTC().instant()

    /** Grafana refuses to store a line, so this goes directly to Loki. A query finds the lines when Loki answers. */
    override suspend fun store(lines: List<LogLine>) {
        val streams = lines.groupBy { it.stream.labels }.map { (labels, own) -> streamOf(labels, own) }
        val body = JsonObject(mapOf("streams" to JsonArray(streams))).toString()
        val request =
            Request
                .Builder()
                .url("http://127.0.0.1:3100/loki/api/v1/push")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
        TestStack.client().newCall(request).execute().use {
            check(it.isSuccessful) { "Loki refused the lines: ${it.code} ${it.body.string()}" }
        }
    }

    private fun streamOf(
        labels: Map<String, String>,
        lines: List<LogLine>,
    ) = JsonObject(
        mapOf(
            "stream" to JsonObject(labels.mapValues { JsonPrimitive(it.value) }),
            "values" to JsonArray(lines.map { JsonArray(listOf(timeOf(it), JsonPrimitive(it.text))) }),
        ),
    )

    private fun timeOf(line: LogLine) =
        JsonPrimitive("${line.time.epochSecond}${"${line.time.nano}".padStart(length = 9, padChar = '0')}")
}
