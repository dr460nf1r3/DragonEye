package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.startSelection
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
}
