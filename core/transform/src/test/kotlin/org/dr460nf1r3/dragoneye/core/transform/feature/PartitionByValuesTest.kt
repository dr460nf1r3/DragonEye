package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A frame for each value.
 *
 * Some cases are ported from public/app/features/transformers/partitionByValues/partitionByValues.test.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
class PartitionByValuesTest {
    private val model = texts("model", "E1", "E2", "C1", "E3", "C2", "C3")
    private val region = texts("region", "Europe", "Europe", "China", "Europe", "China", "China")
    private val status = texts("status", "OK", "FAIL", "OK", "FAIL", "OK", "FAIL")
    private val europe = texts("region", "Europe", "Europe", "Europe")
    private val china = texts("region", "China", "China", "China")

    @Test
    fun `makes a frame for each value`() {
        val parts = listOf(frameOf(model, region, name = "XYZ")).after(PARTITION, options = BY_REGION)

        val expected =
            listOf(
                frameOf(texts("model", "E1", "E2", "E3"), europe, name = "Europe", refId = "A-Europe"),
                frameOf(texts("model", "C1", "C2", "C3"), china, name = "China", refId = "A-China"),
            )
        assertEquals(expected, parts)
    }

    @Test
    fun `a name that the user gave has the name of the frame in it`() {
        val renamed = model.shownAs("myModel")
        val named = model.copy(displayName = "myModel")

        listOf(renamed, named).forEach { field ->
            val parts = listOf(frameOf(field, region, name = "XYZ")).after(PARTITION, options = BY_REGION)

            assertEquals(listOf("model", "region"), parts.first().fields.map { it.name })
            assertEquals(
                listOf("Europe myModel", "China myModel"),
                parts.map { it.fields.first() }.map { it.displayName ?: it.options.displayName },
            )
            assertEquals(listOf(null, null), parts.map { it.fields.last() }.map { it.options.displayName })
        }
    }

    @Test
    fun `makes a frame for each combination of the values of several fields`() {
        val parts = partsOf("""{"asLabels": false}""")

        val expected =
            listOf(
                part("Europe OK", texts("model", "E1"), texts("region", "Europe"), texts("status", "OK")),
                part(
                    "Europe FAIL",
                    texts("model", "E2", "E3"),
                    texts("region", "Europe", "Europe"),
                    texts("status", "FAIL", "FAIL"),
                ),
                part(
                    "China OK",
                    texts("model", "C1", "C2"),
                    texts("region", "China", "China"),
                    texts("status", "OK", "OK"),
                ),
                part("China FAIL", texts("model", "C3"), texts("region", "China"), texts("status", "FAIL")),
            )
        assertEquals(expected, parts)
    }

    @Test
    fun `the values of the first field decide the order`() {
        val frame = frameOf(texts("a", "x", "y", "x"), texts("b", "1", "1", "2"), numbers("v", 1, 2, 3))
        val parts =
            listOf(frame).after(PARTITION, options = """{"fields": ["a", "b"], "naming": {"asLabels": false}}""")

        assertEquals(listOf("x 1", "x 2", "y 1"), parts.map { it.name })
    }

    @Test
    fun `the options build the name of a frame`() {
        val cases =
            mapOf(
                """{"asLabels": false, "withNames": true}""" to
                    listOf(
                        "region=Europe status=OK",
                        "region=Europe status=FAIL",
                        "region=China status=OK",
                        "region=China status=FAIL",
                    ),
                """{"asLabels": false, "append": true}""" to
                    listOf("XYZ Europe OK", "XYZ Europe FAIL", "XYZ China OK", "XYZ China FAIL"),
                """{"asLabels": false, "withNames": true, "append": true}""" to
                    listOf(
                        "XYZ region=Europe status=OK",
                        "XYZ region=Europe status=FAIL",
                        "XYZ region=China status=OK",
                        "XYZ region=China status=FAIL",
                    ),
                """{"asLabels": false, "withNames": true, "separator1": ":", "separator2": "/"}""" to
                    listOf(
                        "region:Europe/status:OK",
                        "region:Europe/status:FAIL",
                        "region:China/status:OK",
                        "region:China/status:FAIL",
                    ),
            )

        cases.forEach { (naming, names) ->
            val parts = partsOf(naming)
            assertEquals(naming, names, parts.map { it.name })
            assertEquals(naming, names.map { "A-$it" }, parts.map { it.refId })
        }
    }

    @Test
    fun `the values can be labels of all fields`() {
        val parts = partsOf("""{"asLabels": true}""")

        assertEquals(List(4) { "XYZ" }, parts.map { it.name })
        assertEquals(List(4) { "A-XYZ" }, parts.map { it.refId })
        assertEquals(List(4) { listOf("model", "region", "status") }, parts.map { part -> part.fields.map { it.name } })
        assertEquals(LABELS.map { labels -> List(3) { labels } }, parts.map { part -> part.fields.map { it.labels } })
    }

    @Test
    fun `leaves out the fields of the values unless the options keep them`() {
        val parts =
            listOf(frameOf(model, region, status, name = "XYZ")).after(PARTITION, options = """{"fields": $FIELDS}""")

        assertEquals(listOf(texts("model", "E1").labeled("region" to "Europe", "status" to "OK")), parts.first().fields)
        assertEquals(LABELS, parts.map { it.fields.single().labels })
    }

    @Test
    fun `changes nothing without a field`() {
        val input = listOf(frameOf(model, region), frameOf(status))

        assertEquals(input, input.after(PARTITION))
        assertEquals(input.take(1), input.after(PARTITION, options = """{"fields": ["other"]}"""))
        assertEquals(emptyList<Frame>(), emptyList<Frame>().after(PARTITION, options = """{"fields": ["other"]}"""))
    }

    private fun partsOf(naming: String): List<Frame> =
        listOf(frameOf(model, region, status, name = "XYZ"))
            .after(PARTITION, options = """{"fields": $FIELDS, "keepFields": true, "naming": $naming}""")

    private fun part(
        name: String,
        vararg fields: Field,
    ) = frameOf(*fields, name = name, refId = "A-$name")

    private companion object {
        const val PARTITION = "partitionByValues"
        const val FIELDS = """["region", "status"]"""
        const val BY_REGION = """{"fields": ["region"], "keepFields": true, "naming": {"asLabels": false}}"""
        val LABELS =
            listOf(
                mapOf("region" to "Europe", "status" to "OK"),
                mapOf("region" to "Europe", "status" to "FAIL"),
                mapOf("region" to "China", "status" to "OK"),
                mapOf("region" to "China", "status" to "FAIL"),
            )
    }
}
