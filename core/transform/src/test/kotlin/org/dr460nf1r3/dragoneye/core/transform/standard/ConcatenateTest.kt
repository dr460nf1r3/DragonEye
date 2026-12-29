package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from packages/grafana-data/src/transformations/transformers/concat.test.ts of Grafana 13.4.0 (Apache-2.0). */
class ConcatenateTest {
    private val abc = frameOf(numbers("A", 1, 2), numbers("Value", 1, 2), name = "ABC")
    private val xyz = frameOf(texts("X", "1", "2", "3"), numbers("", 1, 2, 3), name = "XYZ")

    @Test
    fun `a short column gets missing values`() {
        val expected = listOf(numbers("A", 1, 2, null), numbers("Value", 1, 2, null)) + xyz.fields

        val options = """{"frameNameMode": "drop"}"""
        assertEquals(listOf(Frame("", null, expected)), listOf(abc, xyz).after("concatenate", options))
    }

    @Test
    fun `the name of the frame is a part of the field name`() {
        assertEquals(
            listOf("ABC · A", "ABC", "XYZ · X", "XYZ"),
            listOf(abc, xyz)
                .after("concatenate")
                .single()
                .fields
                .map(Field::name),
        )
    }

    @Test
    fun `the name of the frame is a label`() {
        val options = """{"frameNameMode": "label", "frameNameLabel": "sensor"}"""
        val fields = listOf(abc, frameOf(numbers("n", 1, 2))).after("concatenate", options).single().fields

        val expected = abc.fields.map { it.labeled("sensor" to "ABC") } + numbers("n", 1, 2)
        assertEquals(expected, fields)
    }

    @Test
    fun `a single frame stays as it is`() {
        assertEquals(listOf(abc), listOf(abc).after("concatenate"))
    }
}
