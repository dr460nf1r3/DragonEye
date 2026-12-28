package org.dr460nf1r3.dragoneye.data.prometheus

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrometheusAnswerParserTest {
    /** The regular expression of a variable cuts the options out of this text, so each character counts. */
    @Test
    fun `writes a sample like the query_result function of Grafana`() {
        val samples = samples(recorded("result-vector")) as Outcome.Success

        assertEquals("""up{instance="127.0.0.1:9090",job="prometheus"} 1 1798334037250""", samples.value.first())
        assertEquals(5, samples.value.size)
    }

    @Test
    fun `writes a sample without labels and a time without milliseconds`() {
        val answer = result(type = "vector", result = """[{"metric": {}, "value": [1798334030, "NaN"]}]""")

        assertEquals(Outcome.Success(listOf("{} NaN 1798334030000")), samples(answer))
    }

    @Test
    fun `a scalar and a string are one option without a time`() {
        assertEquals(Outcome.Success(listOf("1.5")), samples(recorded("result-scalar")))
        assertEquals(Outcome.Success(listOf("a")), samples(recorded("result-string")))
    }

    @Test
    fun `names the reason why an answer has no options`() {
        val answers =
            mapOf(
                recorded("result-matrix") to "matrix",
                "<html>" to "JSON",
                """{"status": "success"}""" to "data",
                result(type = "scalar", result = "[1]") to "sample",
                result(type = "vector", result = """[{"metric": {}}]""") to "sample",
            )

        answers.forEach { (answer, reason) -> assertReason(reason, samples(answer)) }
        assertReason("list", PrometheusAnswerParser.names(ApiResponse(200, recorded("result-scalar"))))
    }

    @Test
    fun `an error without a message keeps its status`() {
        val answer = PrometheusAnswerParser.names(ApiResponse(400, "<html>"))

        assertEquals(Outcome.Failure(StackError.Server(400, message = null)), answer)
    }

    private fun assertReason(
        reason: String,
        outcome: Outcome<*>,
    ) {
        val detail = ((outcome as Outcome.Failure).error as StackError.Malformed).detail
        assertTrue("Expected $reason in: $detail", reason in detail)
    }

    private fun samples(answer: String) = PrometheusAnswerParser.samples(ApiResponse(200, answer))

    private fun result(
        type: String,
        result: String,
    ) = """{"status": "success", "data": {"resultType": "$type", "result": $result}}"""
}
