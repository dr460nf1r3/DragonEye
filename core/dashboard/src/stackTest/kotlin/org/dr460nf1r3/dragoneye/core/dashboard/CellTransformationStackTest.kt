package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.fields.ROW_TABLES
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

private const val DASHBOARD = "dragoneye-categories"

/** The transformations that put a series or a table into the cells of a table, with the answers of the real Grafana. */
class CellTransformationStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `each row has the course of its series and the last value`() =
        runTest {
            val table = tableOf("Lines in cells")
            val modes = table.fields.single { it.name == "mode" }.column as Column.Texts
            val trends = (table.fields.last().column as Column.Nested).values.map { requireNotNull(it).single() }

            assertTrue("${modes.values}", modes.values.containsAll(listOf("idle", "user")))
            trends.forEach { trend ->
                val values = (trend.fields.last().column as Column.Numbers).values
                assertTrue("$values", values.isNotEmpty())
                assertEquals(values.last { it != null }, trend.value)
            }
        }

    @Test
    fun `each row has the table of its group`() =
        runTest {
            val table = tableOf("Rows with tables")
            val disks = (table.fields.last().column as Column.Nested).values.map { requireNotNull(it).single() }

            assertEquals(listOf("host", "used (max)", ROW_TABLES), table.fields.map { it.name })
            assertEquals(Column.Texts(listOf("web-1", "db-1")), table.fields.first().column)
            val names = disks.map { (it.fields.first().column as Column.Texts).values }
            assertEquals(listOf(listOf("sda", "sdb"), listOf("sda")), names)
        }

    @Test
    fun `a link of a value has the address of Grafana`() =
        runTest {
            val panels = WiredApp().openWithToken(profile, uid = DASHBOARD).rows.flatMap { it.panels }
            val panel = panels.single { it.title == "Rows with tables" }
            val rule = panel.fields.overrides.single()
            val point =
                DataPoint(
                    text = "",
                    seriesName = "",
                    links = rule.options.links.orEmpty(),
                    zone = ZoneOffset.UTC,
                    names = { name, path -> if (name == "__value") "${path.joinToString("")}-1" else null },
                )

            val start =
                DashboardStart(
                    selection = VariableSelection(mapOf("host" to valueOf("raw-1")), fromLink = setOf("host")),
                )
            val target = ResolvedLink.Target.OneDashboard(DASHBOARD, start)
            assertEquals(listOf(ResolvedLink("Disks of text-1", target)), point.resolvedLinks())
        }

    private suspend fun tableOf(title: String): Frame {
        val state = WiredApp().run { statesByTitle(profile, openWithToken(profile, DASHBOARD)) }.getValue(title)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyList<String>(), state.data.unsupportedTransformations)
        return state.data.frames.single()
    }
}
