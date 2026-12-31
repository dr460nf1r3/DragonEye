package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.logs.logsTable
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.Origin
import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertListContent.State
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Test

private const val DASHBOARD = "dragoneye-lists"

/** The lists of a dashboard get their options and their rows from the real servers. */
class ListPanelStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `an alert list has the rules of Prometheus with their state and labels`() =
        runTest {
            val app = WiredApp()
            val panels = app.openWithToken(profile, DASHBOARD).rows.flatMap { it.panels }
            val content = panels.map { it.content }.filterIsInstance<AlertListContent>().single()
            val items = app.items("Alerts") as AlertItems

            assertEquals(Origin.Source(name = "Prometheus", uid = "prometheus"), content.origin)
            val rows =
                items.sections
                    .single()
                    .rows
                    .associateBy { it.name }
            val states = listOf("AlwaysFiring", "AlwaysPending").map { rows.getValue(it).state }
            assertEquals(listOf(State.FIRING, State.PENDING), states)
            assertEquals(mapOf("severity" to "warning"), rows.getValue("AlwaysFiring").labels)
            assertEquals(null, items.unread)
        }

    @Test
    fun `a dashboard list has the dashboards of its search`() =
        runTest {
            val items = WiredApp().items("Dashboards of the test") as DashboardItems

            val found = items.sections.single { it.kind == DashboardItems.Kind.FOUND }
            assertEquals(listOf(DashboardItems.Kind.FOUND), items.sections.map { it.kind })
            val dashboards = checkNotNull(found.dashboards)
            assertEquals("Panel lists", dashboards.single { it.uid == DASHBOARD }.title)
            assertEquals(emptyList<String>(), dashboards.map { it.title }.filterNot { "Panel" in it })
            assertEquals(TimeWindow(from = "now-15m", to = "now"), items.start.window)
        }

    @Test
    fun `an annotations list has the annotations of another dashboard with a link to it`() =
        runTest {
            val items = WiredApp().items("Annotations") as AnnotationItems

            val note = items.rows.single { it.annotation.text == "Changed the scrape interval" }
            assertEquals("dragoneye-annotations", note.target?.uid)
            assertEquals(null, note.panel)
        }

    @Test
    fun `a logs table has the chosen labels of its lines`() =
        runTest {
            val app = WiredApp()
            val resolved = app.openWithToken(profile, DASHBOARD)
            val content =
                resolved.rows
                    .asSequence()
                    .flatMap { it.panels }
                    .map { it.content }
                    .filterIsInstance<LogsTableContent>()
            val data = app.dataOf("Log lines as a table", profile, resolved)

            val table = checkNotNull(data.logsTable(content.single(), FieldOptions()))

            assertEquals(
                listOf("job", "level"),
                table.frame.fields
                    .map { it.name }
                    .take(2),
            )
            assertEquals(
                true,
                "node" in
                    (
                        table.frame.fields
                            .first()
                            .column as Column.Texts
                    ).values,
            )
            assertEquals(false, table.sort.single().isDescending)
        }

    private suspend fun WiredApp.items(title: String): PanelItems =
        checkNotNull(dataOf(title, profile, openWithToken(profile, DASHBOARD)).items)
}
