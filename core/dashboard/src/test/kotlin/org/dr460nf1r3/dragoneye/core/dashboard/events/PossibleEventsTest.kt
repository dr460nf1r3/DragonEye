package org.dr460nf1r3.dragoneye.core.dashboard.events

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationQuery.Source
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
import org.junit.Test

private val WITHOUT_QUERY = chart("2", expression = "")

class PossibleEventsTest {
    @Test
    fun `only a chart with a query and a time axis can have alert states`() {
        assertEquals(listOf("1"), chartsWith(chart("1"), WITHOUT_QUERY, panel("3"), hasAlertStates = true))
        assertEquals(emptyList<String>(), chartsWith(chart("1"), hasAlertStates = false))
    }

    @Test
    fun `an annotation query can reach the charts that it selects`() {
        val panels = arrayOf(chart("1"), WITHOUT_QUERY, panel("3"))
        val only = AnnotationQuery.PanelChoice(ids = listOf(1), isExcluding = false)

        assertEquals(listOf("1", "2"), chartsWith(*panels, query = query(OWN)))
        assertEquals(listOf("1"), chartsWith(*panels, query = query(OWN, panels = only)))
        assertEquals(listOf("2"), chartsWith(*panels, query = query(OWN, panels = only.copy(isExcluding = true))))
    }

    @Test
    fun `a query that never runs needs no space`() {
        val idle =
            listOf(query(OWN).copy(isOn = false), query(TAGGED.copy(tags = emptyList())), query(Source.Unsupported))

        assertEquals(List(idle.size) { emptyList<String>() }, idle.map { chartsWith(chart("1"), query = it) })
    }

    private fun chartsWith(
        vararg panels: Panel,
        query: AnnotationQuery? = null,
        hasAlertStates: Boolean = false,
    ): List<String> {
        var keys = emptyList<String>()
        runTest {
            val resolved = EngineBench(this).resolve(dashboard(rowOf(*panels)))
            keys = resolved.chartsWithEvents(listOfNotNull(query), hasAlertStates).map { it.value }
        }
        return keys
    }
}
