package org.dr460nf1r3.dragoneye.data.prometheus

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.seriesText
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.math.BigDecimal
import java.time.format.DateTimeParseException

/** Reads the answers of the HTTP API of Prometheus. */
internal object PrometheusAnswerParser {
    private const val BAD_REQUEST = 400

    // Prometheus writes an empty list as `null` in some answers, and then the property has its default value.
    private val tolerant =
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

    private val milliseconds = BigDecimal(1000)

    /** The part `data` of the answer in the [format]. */
    fun <T> data(
        response: ApiResponse,
        format: DeserializationStrategy<T>,
    ): Outcome<T> =
        read(response) { data ->
            try {
                Outcome.Success(tolerant.decodeFromJsonElement(format, data))
            } catch (exception: SerializationException) {
                malformed("The answer has other fields: $exception")
            } catch (exception: DateTimeParseException) {
                malformed("The answer has another time: $exception")
            }
        }

    /** The answer for labels and for the values of a label. */
    fun names(response: ApiResponse): Outcome<List<String>> =
        read(response) { data ->
            (data as? JsonArray)?.let { names -> Outcome.Success(names.mapNotNull(::textOf)) }
                ?: malformed("The answer is not a list of names")
        }

    /** The answer for series, which has the labels of each one. */
    fun series(response: ApiResponse): Outcome<List<String>> =
        read(response) { data ->
            (data as? JsonArray)?.let { series -> Outcome.Success(series.map { seriesText(labelsOf(it)) }) }
                ?: malformed("The answer is not a list of series")
        }

    /** The samples as text, in the form that the function `query_result()` of Grafana gives. */
    fun samples(response: ApiResponse): Outcome<List<String>> =
        read(response) { data ->
            val type = textOf((data as? JsonObject)?.get("resultType")).orEmpty()
            val result = (data as? JsonObject)?.get("result") as? JsonArray ?: JsonArray(emptyList())
            val texts = textsOf(type, result)
            when {
                texts == null -> malformed("A variable cannot use a result of the type $type")
                null in texts -> malformed("The $type has a sample without a value")
                else -> Outcome.Success(texts.filterNotNull())
            }
        }

    private fun textsOf(
        type: String,
        result: JsonArray,
    ): List<String?>? =
        when (type) {
            "scalar", "string" -> listOf(textOf(result.getOrNull(1)))
            "vector" -> result.map { sampleText(it as? JsonObject) }
            else -> null
        }

    private fun sampleText(sample: JsonObject?): String? {
        val point = sample?.get("value") as? JsonArray
        val time = textOf(point?.getOrNull(0))?.toBigDecimalOrNull()
        val value = textOf(point?.getOrNull(1))
        if (time == null || value == null) return null
        val timestamp = time.multiply(milliseconds).toBigInteger()
        return "${seriesText(labelsOf(sample?.get("metric")))} $value $timestamp"
    }

    private fun labelsOf(metric: JsonElement?): Map<String, String> =
        (metric as? JsonObject).orEmpty().mapValues { textOf(it.value).orEmpty() }

    private inline fun <T> read(
        response: ApiResponse,
        convert: (JsonElement) -> Outcome<T>,
    ): Outcome<T> {
        val answer = objectOf(response.body)
        val data = answer?.get("data")
        return when {
            response.status == BAD_REQUEST -> Outcome.Failure(StackError.Server(response.status, messageOf(answer)))
            answer == null -> malformed("The answer of Prometheus is not a JSON object")
            data == null -> malformed("The answer of Prometheus has no data")
            else -> convert(data)
        }
    }

    // Prometheus has the reason in `error`, and Grafana has it in `message` when it does not forward the request.
    private fun messageOf(answer: JsonObject?) = textOf(answer?.get("error")) ?: textOf(answer?.get("message"))

    private fun objectOf(text: String): JsonObject? =
        try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: SerializationException) {
            null
        }

    private fun textOf(element: JsonElement?): String? = (element as? JsonPrimitive)?.contentOrNull

    private fun malformed(detail: String) = Outcome.Failure(StackError.Malformed(detail))
}
