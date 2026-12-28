package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Target
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.junit.Assert.assertEquals
import org.junit.Test

/** Prometheus counts a sample in each bucket above its value. A user wants to see each sample one time. */
class BucketTableTest {
    @Test
    fun `subtracts the bucket below from each bucket, in the order of the limits`() {
        val frame =
            bucketsOf(
                series("10, 10, 0", le = "10"),
                series("30, 10, 35", le = "+Inf"),
                series("20, 10, 30", le = "20"),
                series("5, 9, 0", le = "2.5"),
            ).single()

        assertEquals(Frame.Type.HEATMAP_ROWS, frame.type)
        assertEquals(listOf("Time", "2.5", "10", "20", "+Inf"), frame.fields.map { it.name })
        val expected =
            listOf(
                listOf(5.0, 9.0, 0.0),
                listOf(5.0, 1.0, 0.0),
                listOf(10.0, 0.0, 30.0),
                listOf(10.0, 0.0, 5.0),
            )
        assertEquals(expected, numbersOf(frame))
    }

    @Test
    fun `gives one table for each histogram, named with the other labels`() {
        val frames =
            bucketsOf(
                series("1", le = "1", labels = mapOf("job" to "a")),
                series("4", le = "1", labels = mapOf("job" to "b")),
                series("3", le = "2", labels = mapOf("job" to "a")),
                series("9", le = "2", labels = mapOf("job" to "b")),
            )

        assertEquals(listOf("""{job="a"}""", """{job="b"}"""), frames.map { it.name })
        assertEquals(listOf(listOf(1.0), listOf(2.0)), numbersOf(frames.first()))
        assertEquals(listOf(listOf(4.0), listOf(5.0)), numbersOf(frames.last()))
    }

    /** A counter that starts again can be lower than the bucket below, and a missing value counts as zero. */
    @Test
    fun `a bucket never has a negative number`() {
        val frame = bucketsOf(series("5, 5, null", le = "1"), series("3, null, 4", le = "2")).single()

        assertEquals(listOf(listOf(5.0, 5.0, null), listOf(0.0, 0.0, 4.0)), numbersOf(frame))
    }

    @Test
    fun `a legend with the limit gives the names of the buckets`() {
        val named = listOf("1", "10", "5").map { series(it, le = it, name = "$it ms") }

        val frame = bucketsOf(*named.toTypedArray()).single()

        assertEquals(listOf("Time", "1 ms", "5 ms", "10 ms"), frame.fields.map { it.name })
        assertEquals(listOf(listOf(1.0), listOf(4.0), listOf(5.0)), numbersOf(frame))
    }

    @Test
    fun `a native histogram and the answer of another data source stay as they are`() {
        val cells = series("1", le = "1", meta = """{"type": "heatmap-cells", "custom": {"resultType": "matrix"}}""")
        val other = series("1", le = "1", meta = "{}")

        listOf(cells, other).forEach { series ->
            assertEquals(
                "Value",
                bucketsOf(series)
                    .single()
                    .fields
                    .last()
                    .name,
            )
        }
    }

    @Test
    fun `the buckets come after the series of the other queries`() {
        val answer = answerOf("Buckets" to listOf(series("1", le = "1")), "Up" to listOf(series("2", le = "x")))
        val targets = listOf(target("Buckets", format = "heatmap"), target("Up"))

        assertEquals(listOf("Up", "Buckets"), framesOf(answer, targets).map { it.refId })
    }

    private fun bucketsOf(vararg series: String): List<Frame> =
        framesOf(answerOf("A" to series.toList()), listOf(target("A", format = "heatmap")))

    private fun framesOf(
        answer: String,
        targets: List<Target>,
    ) = (QueryAnswerParser(targets).parse(ApiResponse(200, answer)) as Outcome.Success).value.frames

    private fun answerOf(vararg results: Pair<String, List<String>>) =
        results.joinToString(prefix = """{"results": {""", postfix = "}}") { (refId, frames) ->
            """"$refId": {"frames": [${frames.joinToString()}]}"""
        }

    // Grafana only names a series if the query has a legend.
    private fun series(
        values: String,
        le: String,
        labels: Map<String, String> = emptyMap(),
        name: String? = null,
        meta: String = """{"custom": {"resultType": "matrix"}}""",
    ): String {
        val all = (labels + ("le" to le)).entries.joinToString { (label, text) -> """"$label": "$text"""" }
        val config = name?.let { """, "config": {"displayNameFromDS": "$it"}""" }.orEmpty()
        val title = name?.let { """"name": "$it", """ }.orEmpty()
        val times = values.split(',').indices.joinToString()
        val fields =
            """{"name": "Time", "type": "time"}, {"name": "Value", "type": "number", "labels": {$all}$config}"""
        return """{"schema": {$title"meta": $meta, "fields": [$fields]}, "data": {"values": [[$times], [$values]]}}"""
    }

    private fun numbersOf(frame: Frame) = frame.fields.drop(1).map { (it.column as Column.Numbers).values }
}
