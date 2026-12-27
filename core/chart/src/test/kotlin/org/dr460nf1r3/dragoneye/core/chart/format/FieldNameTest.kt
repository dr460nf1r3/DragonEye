package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The names of the series. Some cases are ported from packages/grafana-data/src/field/fieldState.test.ts of Grafana
 * 13.4.0 (Apache-2.0).
 */
class FieldNameTest {
    private val labelled = numberField(labels = mapOf("job" to "node", "instance" to "a:9100"))

    @Test
    fun `the name of the dashboard wins`() {
        assertEquals("Received", nameOf(numberField(displayName = "receive"), "Received"))
        assertEquals("node on a:9100", nameOf(labelled, "\${__field.labels.job} on \${__field.labels.instance}"))
        assertEquals("", nameOf(labelled, "\${__field.labels.missing}"))
        assertEquals("Value", nameOf(labelled, "\${__field.name}"))
    }

    @Test
    fun `the legend of the data source is next`() {
        assertEquals("receive", nameOf(numberField(displayName = "receive", labels = mapOf("a" to "b"))))
    }

    @Test
    fun `a series without a legend shows its labels`() {
        assertEquals("""{instance="a:9100", job="node"}""", nameOf(labelled))
        assertEquals("up", nameOf(numberField(name = "up")))
    }

    @Test
    fun `a value without labels has the name of its frame`() {
        val field = numberField()

        assertEquals("Load", nameOf(field, frames = listOf(frameOf(field, name = "Load"))))
        assertEquals("Value", nameOf(field))
    }

    @Test
    fun `a single label shows only its value`() {
        val frames = listOf("a", "b").map { frameOf(numberField(labels = mapOf("pod" to it))) }

        assertEquals("a", nameOf(frames.first().fields.first(), frames = frames))
    }

    @Test
    fun `different frame names are a part of the name`() {
        val frames = listOf("first", "second").map { frameOf(numberField(name = "up"), name = it) }

        assertEquals("second up", sourceName(frames.last().fields.single(), frames.last(), frames))
    }

    @Test
    fun `equal names get a number`() {
        val fields = listOf(numberField(name = "a"), numberField(name = "a"), numberField(name = "b"))
        val frame = frameOf(*fields.toTypedArray())

        assertEquals(listOf("a 1", "a 2", "b"), fields.map { sourceName(it, frame, listOf(frame)) })
    }

    @Test
    fun `the name of the series can be a part`() {
        assertEquals("up!", nameOf(numberField(name = "up"), "\${__series.name}!"))
    }

    private fun nameOf(
        field: Field,
        displayName: String? = null,
        frames: List<Frame> = listOf(frameOf(field)),
    ) = fieldName(
        field = field,
        frame = frames.first(),
        allFrames = frames,
        options = FieldOptions(displayName = displayName),
    )
}
