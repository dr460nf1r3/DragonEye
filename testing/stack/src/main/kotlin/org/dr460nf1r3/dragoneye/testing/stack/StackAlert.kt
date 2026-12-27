package org.dr460nf1r3.dragoneye.testing.stack

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * An alert that a test fires and resolves. It goes directly to Alertmanager, as from Prometheus, so a test does not
 * wait for a rule. The name is new for each object, so parallel tests and an earlier run do not see it.
 */
class StackAlert(
    private val labels: Map<String, String> = emptyMap(),
    val name: String = "Test-${UUID.randomUUID()}",
    private val clock: Clock = Clock.systemUTC(),
) {
    private val startedAt = clock.instant()

    /** Alertmanager resolves the alert after some minutes if the test does not do it. */
    fun fire() {
        post(end = clock.instant() + LIFETIME)
    }

    fun resolve() {
        post(end = clock.instant())
    }

    /** Null until Alertmanager has the alert. */
    fun fingerprint(): String? =
        alerts()
            .find { it.labels()["alertname"] == JsonPrimitive(name) }
            ?.run { getValue("fingerprint").jsonPrimitive.content }

    private fun post(end: Instant) {
        val alert =
            mapOf(
                LABELS to textsOf(labels + ("alertname" to name)),
                "annotations" to textsOf(mapOf("summary" to "Alert of a test")),
                "startsAt" to JsonPrimitive("$startedAt"),
                "endsAt" to JsonPrimitive("$end"),
                "generatorURL" to JsonPrimitive("https://prometheus.example.org/graph?g0.expr=up"),
            )
        val body = JsonArray(listOf(JsonObject(alert))).toString().toRequestBody("application/json".toMediaType())
        val request =
            Request
                .Builder()
                .url("$ALERTMANAGER/api/v2/alerts")
                .post(body)
                .build()
        TestStack.client().newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Alertmanager refused the alert: ${response.body.string()}" }
        }
    }

    private fun textsOf(texts: Map<String, String>) = JsonObject(texts.mapValues { JsonPrimitive(it.value) })

    internal companion object {
        private const val LABELS = "labels"
        private const val ALERTMANAGER = "http://127.0.0.1:9093"
        private val LIFETIME = Duration.ofMinutes(5)

        /** The labels of the alerts that fire, for the test of this class. */
        fun firing(): List<JsonObject> = alerts().map { it.labels() }

        private fun JsonObject.labels() = getValue(LABELS).jsonObject

        private fun alerts(): List<JsonObject> {
            val request = Request.Builder().url("$ALERTMANAGER/api/v2/alerts").build()
            return TestStack.client().newCall(request).execute().use { response ->
                Json.parseToJsonElement(response.body.string()).jsonArray.map { it.jsonObject }
            }
        }
    }
}
