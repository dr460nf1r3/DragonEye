package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.E

/**
 * One number goes through each function. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculateUnaryTest {
    @Test
    fun `calculates each function of a number`() {
        val cases =
            mapOf<String, Pair<List<Number?>, List<Number>>>(
                "abs" to (listOf(1, -10, null) to listOf(1, 10, Double.NaN)),
                "exp" to (listOf(0, 1) to listOf(1, E)),
                "ln" to (listOf(1, E, -1) to listOf(0, 1, Double.NaN)),
                "round" to (listOf(2.5, -2.5, 0.49999999999999994, 1.6) to listOf(3, -2, 0, 2)),
                "floor" to (listOf(1.7, -1.2) to listOf(1, -2)),
                "ceil" to (listOf(1.2, -1.7) to listOf(2, -1)),
            )

        cases.forEach { (operator, case) ->
            val (values, results) = case
            assertEquals(numbers("$operator(A)", *results.toTypedArray()), resultOf(operator, values))
        }
    }

    @Test
    fun `calculates the share of the total`() {
        val cases =
            mapOf<List<Number>, List<Number>>(
                listOf(1, 2, 3, 4) to listOf(0.1, 0.2, 0.3, 0.4),
                listOf(1, 0, 5, 4) to listOf(0.1, 0.0, 0.5, 0.4),
                listOf(1, Double.POSITIVE_INFINITY, 5, 4) to listOf(0.1, Double.POSITIVE_INFINITY, 0.5, 0.4),
                listOf(0, 0, 0, 0) to listOf(0.0, 0.0, 0.0, 0.0),
                listOf(Double.NaN, Double.NaN, 2, 4) to listOf(Double.NaN, Double.NaN, 2 / 6.0, 4 / 6.0),
            )

        cases.forEach { (values, results) ->
            assertEquals(numbers("percent(A)", *results.toTypedArray()), resultOf("percent", values))
        }
    }

    @Test
    fun `an unknown function or field changes nothing`() {
        listOf(""""operator": "sin", "fieldName": "A"""", """"fieldName": "D"""").forEach { unary ->
            assertEquals(listOf(SERIES_A), calculated(SERIES_A, options = """"mode": "unary", "unary": {$unary}"""))
        }
    }

    private fun resultOf(
        operator: String,
        values: List<Number?>,
    ): Field {
        val options = """"mode": "unary", "unary": {"fieldName": "A", "operator": "$operator"}, "replaceFields": true"""
        return calculated(frameOf(numbers("A", *values.toTypedArray())), options = options).single().fields.single()
    }
}
