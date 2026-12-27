package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-data/src/utils/labels.test.ts and packages/grafana-data/src/field/fieldState.test.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
class SeriesNameTest {
    @Test
    fun `finds the labels that all sets have`() {
        val foo = mapOf("foo" to "bar")

        assertEquals(emptyMap<String, String>(), commonLabels(listOf(emptyMap(), emptyMap())))
        assertEquals(emptyMap<String, String>(), commonLabels(listOf(foo, emptyMap())))
        assertEquals(emptyMap<String, String>(), commonLabels(listOf(emptyMap(), foo)))
        assertEquals(emptyMap<String, String>(), commonLabels(listOf(mapOf("foo" to "42", "baz" to "bar"), foo)))
        assertEquals(foo, commonLabels(listOf(foo)))
        assertEquals(foo, commonLabels(listOf(foo + ("baz" to "1"), foo + ("baz" to "2"))))
    }

    @Test
    fun `uses only the value if there is only one label`() {
        assertEquals("Server A", nameOfFirst(frame(null, mapOf("name" to "Server A"))))
    }

    @Test
    fun `adds the name of the frame only if the names differ`() {
        val labels = mapOf("name" to "Server A")

        assertEquals("Server A", nameOfFirst(frame("Series A", labels), frame("Series A", mapOf("name" to "Server B"))))
        assertEquals("Series A Server A", nameOfFirst(frame("Series A", labels), frame("Series B", labels)))
    }

    @Test
    fun `uses the names and values if there are two labels`() {
        val labels = mapOf("name" to "Server A", "mode" to "B")

        assertEquals("""{mode="B", name="Server A"}""", nameOfFirst(frame(null, labels)))
    }

    @Test
    fun `falls back to the name of the frame`() {
        assertEquals("Series A", nameOfFirst(frame("Series A", emptyMap())))
        assertEquals("Value", nameOfFirst(frame(null, emptyMap())))
    }

    private fun nameOfFirst(vararg frames: Frame): String =
        seriesName(frames.first(), frames.toList(), common = emptyMap())

    private fun frame(
        name: String?,
        labels: Map<String, String>,
    ): Frame {
        val value = Field(name = "Value", labels = labels, displayName = null, column = Column.Numbers(listOf(1.0)))
        return Frame("A", name, listOf(value))
    }
}
