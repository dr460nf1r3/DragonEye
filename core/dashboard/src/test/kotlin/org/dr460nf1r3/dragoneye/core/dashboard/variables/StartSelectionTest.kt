package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.asKept
import org.dr460nf1r3.dragoneye.core.dashboard.model.checked
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.selecting
import org.junit.Assert.assertEquals
import org.junit.Test

class StartSelectionTest {
    private val filters =
        Variable.Filters(
            name = "filters",
            label = null,
            isHidden = false,
            saved = null,
            sourceUid = "prom",
            hasGroups = true,
            oldGroupName = "by",
        )
    private val dashboard = dashboard(variables = listOf(filters))
    private val sections = mapOf(SectionKey("Row") to mapOf("job" to chosen("a")))

    @Test
    fun `a link wins over the kept choice, which gives the other values`() {
        val kept = VariableSelection(mapOf("job" to chosen("a"), "zone" to chosen("b")), sections)

        val start = dashboard.startSelection(kept, link = selecting("job" to chosen("c")))

        assertEquals(VariableSelection(mapOf("job" to chosen("c"), "zone" to chosen("b")), sections), start)
        assertEquals(selecting("job" to chosen("c")), dashboard.startSelection(null, selecting("job" to chosen("c"))))
    }

    @Test
    fun `an old link with groups also wins over the kept filters`() {
        val kept = selecting("filters" to VariableValue.Filtered(emptyList(), groups = listOf("zone")))
        val link = selecting("by" to chosen("job"))

        assertEquals(link, dashboard.startSelection(kept, link))
        assertEquals(kept, dashboard.startSelection(kept, VariableSelection()))
    }

    @Test
    fun `a value of an earlier visit does not count any more when the variable has lost it`() =
        runTest {
            val variable = customVariable("host", optionsOf("a", "b"), MULTI)
            val gone = selecting("host" to chosen("old"))
            val bench = EngineBench(this)
            val valueWith =
                suspend { selection: VariableSelection ->
                    bench
                        .resolve(dashboard(rowOf(), variables = listOf(variable)), selection)
                        .variables
                        .single()
                        .value
                }

            assertEquals(chosen("a"), valueWith(gone.asKept()))
            assertEquals(chosen("b"), valueWith(selecting("host" to chosen("old", "b")).asKept()))
            assertEquals(chosen("old"), valueWith(gone))
        }

    @Test
    fun `only the values without a newer one stay kept`() {
        val kept = selecting("a" to chosen("1"), "b" to chosen("1")).asKept()
        val start = dashboard.startSelection(kept, link = selecting("b" to chosen("2")))

        assertEquals(setOf(VariableKey("a")), start.kept)
        assertEquals(selecting("a" to chosen("1"), "b" to chosen("2")), start.copy(kept = emptySet()))
    }

    @Test
    fun `a surface gets the kept values that the dashboard still offers`() =
        runTest {
            val section = SectionKey("row")
            val row = rowOf().copy(key = section, variables = listOf(custom("disk", "sda", "sdb")))
            val dashboard = dashboard(row, variables = listOf(custom("host", "a", "b"), custom("job", "x", "y")))
            val kept =
                selecting("host" to chosen("old"), "job" to chosen("y"), "gone" to chosen("z"))
                    .copy(sections = mapOf(section to mapOf("disk" to chosen("sdb"))))
                    .asKept()

            val checked = EngineBench(this).resolve(dashboard, kept).checked(kept)

            val expected =
                selecting("job" to chosen("y")).copy(sections = mapOf(section to mapOf("disk" to chosen("sdb"))))
            assertEquals(expected, checked)
        }

    private fun custom(
        name: String,
        vararg options: String,
    ) = customVariable(name, optionsOf(*options), SINGLE)
}
