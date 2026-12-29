package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val LONG = 10_000
private const val VALUES = 2_000

/** A long name or argument is in the text one time for each value, so a check of the complete text is too late. */
class FormatLengthTest {
    private val value =
        ReferencedValue(
            name = "n".repeat(LONG),
            options = List(VALUES) { ReferencedValue.single("v", value = "a").options.single() },
            isList = true,
        )
    private val argument = "s".repeat(LONG)

    @Test
    fun `no format builds more than the room and one more value`() {
        val room = 50_000
        val formats = ValueFormat.entries.map { it.name.lowercase() }

        val lengths = formats.associateWith { formatOf(it, value.copy(room = room)).length }

        val limit = room + 4 * LONG
        assertEquals(emptyMap<String, Int>(), lengths.filterValues { it > limit })
        listOf("join", "customqueryparam", "distributed", "queryparam").forEach { name ->
            assertTrue("$name is cut only after the room", lengths.getValue(name) > room)
        }
    }

    @Test
    fun `a text that does not fit fails the query, also in the address of the page`() {
        val variable = customVariable(value.name, value.options, MULTI)
        val all = chosen(*Array(VALUES) { "a" })
        val values = Interpolation(listOf(ResolvedVariable(variable, value.options, all)), Globals(emptyMap()))

        listOf("join:$argument", "customqueryparam:$argument", "distributed", "queryparam").forEach { format ->
            val result = values.query("\${${value.name}:$format}", QueryLanguage.PROMQL)
            assertEquals(format, Outcome.Failure(StackError.TextTooLong), result)
        }
        assertTrue(values.variables.addressQuery(room = LONG).length < 4 * LONG)
    }

    private fun formatOf(
        name: String,
        value: ReferencedValue,
    ) = ValueFormat.format("$name:$argument:$argument", value)
}
