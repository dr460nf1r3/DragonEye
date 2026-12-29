package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The names of the series. Some cases are ported from packages/grafana-data/src/field/fieldState.test.ts of Grafana
 * 13.4.0 (Apache-2.0).
 */
class FieldNamesTest {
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
    fun `the name of a transformation wins over the legend of the data source`() {
        val field = numberField(name = "up").copy(displayName = "legend", options = FieldOptions(displayName = "new"))

        assertEquals("new", sourceName(field, frameOf(field), listOf(frameOf(field))))
        val unnamed = field.copy(options = FieldOptions(displayName = ""))
        assertEquals("legend", sourceName(unnamed, frameOf(unnamed), listOf(frameOf(unnamed))))
    }

    private fun numberField(name: String) =
        Field(name = name, labels = emptyMap(), displayName = null, column = Column.Numbers(listOf(1.0)))

    private fun frameOf(
        vararg fields: Field,
        name: String? = null,
    ) = Frame(refId = "A", name = name, fields = fields.toList())
}
