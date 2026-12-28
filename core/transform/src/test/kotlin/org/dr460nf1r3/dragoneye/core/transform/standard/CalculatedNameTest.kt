package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The names of the results without an alias. Ported from
 * packages/grafana-data/src/transformations/transformers/calculateField.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class CalculatedNameTest {
    @Test
    fun `the name says what is calculated`() {
        val x = """"field": "x""""
        val cases =
            mapOf(
                """"alias": "My Custom Name"""" to "My Custom Name",
                """"mode": "cumulativeFunctions", "cumulative": {"reducer": "sum", $x}""" to "cumulative sum(x)",
                """"mode": "cumulativeFunctions", "cumulative": {"reducer": "mean"}""" to "cumulative mean",
                """"mode": "windowFunctions", "window": {"windowAlignment": "trailing", $x}""" to
                    "trailing moving mean(x)",
                """"mode": "windowFunctions", "window": {"windowAlignment": "centered"}""" to "centered moving mean",
                """"mode": "unary", "unary": {"operator": "abs", "fieldName": "x"}""" to "abs(x)",
                """"mode": "binary", "binary": {"left": $FIELD, "right": $FIELD}""" to "x + x",
                """"mode": "binary", "binary": {"left": {"fixed": "10"}, "operator": "*", "right": "5"}""" to "10 * 5",
                """"mode": "binary", "binary": {"left": "$1", "right": "5"}""" to "",
                """"mode": "reduceRow", "reduce": {"reducer": "mean"}""" to "Mean",
                """"mode": "index"""" to "Row",
                """"mode": "template", "template": {"template": "a"}""" to "Template",
            )

        cases.forEach { (options, name) ->
            val frame = frameOf(numbers("x", 1), numbers("$1", 1))
            assertEquals(
                options,
                name,
                calculated(frame, options = options)
                    .single()
                    .fields
                    .last()
                    .name,
            )
        }
    }

    private companion object {
        const val FIELD = """{"matcher": {"id": "byName", "options": "x"}}"""
    }
}
