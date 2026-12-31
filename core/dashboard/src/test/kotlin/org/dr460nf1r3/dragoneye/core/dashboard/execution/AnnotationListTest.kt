package org.dr460nf1r3.dragoneye.core.dashboard.execution

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.EngineBench
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListRequest
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.dr460nf1r3.dragoneye.core.dashboard.viewOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

private val NOTE = Instant.parse("2026-12-24T10:00:00Z")

/** Ported from public/app/plugins/panel/annolist/AnnoListPanel.test.tsx of Grafana 13.4.0 (AGPL-3.0-only). */
class AnnotationListTest {
    @Test
    fun `asks for the newest annotations of all dashboards and of all times`() =
        runTest {
            val bench = EngineBench(this)

            bench.show(AnnotationListContent())

            val expected = AnnotationListRequest(limit = 10, tags = emptyList(), dashboardUid = null, range = null)
            assertEquals(listOf(expected), bench.annotations.listRequests)
        }

    @Test
    fun `asks for the tags, the dashboard and the period of the options`() =
        runTest {
            val bench = EngineBench(this)
            val tags = listOf("deploy", "\$host", "\$nothing")

            bench.show(AnnotationListContent(limit = 3, tags = tags, isOfDashboard = true, isInPeriod = true))

            val expected =
                AnnotationListRequest(
                    limit = 3,
                    tags = listOf("deploy", "alpha"),
                    dashboardUid = "node",
                    range = TimeRange(start = START - Duration.ofHours(1), end = START),
                )
            assertEquals(listOf(expected), bench.annotations.listRequests)
        }

    @Test
    fun `an annotation opens its dashboard with the time before and after it`() =
        runTest {
            val content = AnnotationListContent(before = "1h", after = "2d")
            val end = NOTE + Duration.ofMinutes(20)

            val rows =
                EngineBench(this).rows(
                    content,
                    note(dashboard = "disk", panel = 7, end = end),
                    note(dashboard = null, panel = null),
                )

            val starts = rows.map { row -> row.target?.run { uid to start.window } }
            assertEquals(
                listOf(
                    "disk" to windowOf(start = NOTE - Duration.ofHours(1), end = end + Duration.ofDays(2)),
                    "node" to windowOf(start = NOTE - Duration.ofHours(1), end = NOTE + Duration.ofDays(2)),
                ),
                starts,
            )
            assertEquals(listOf(null, null), rows.map { it.panel })
        }

    @Test
    fun `a length that nobody can read is five minutes`() =
        runTest {
            val expected = windowOf(start = NOTE - Duration.ofMinutes(5), end = NOTE + Duration.ofMinutes(5))

            listOf("" to "", "m" to "-10m", "10x" to "10 m").forEach { (before, after) ->
                val content = AnnotationListContent(before = before, after = after)
                val row = EngineBench(this).rows(content, note()).single()
                assertEquals("$before and $after", expected, row.target?.run { start.window })
            }
        }

    @Test
    fun `an annotation without a time opens nothing`() =
        runTest {
            val row = EngineBench(this).rows(AnnotationListContent(), note().copy(start = Instant.EPOCH)).single()

            assertEquals(listOf(null, null), listOf(row.target, row.panel))
        }

    @Test
    fun `an annotation of this dashboard opens its panel, if the option is on`() =
        runTest {
            val notes = arrayOf(note(panel = 4), note(panel = 99), note(dashboard = "disk", panel = 4))

            val shown = EngineBench(this).rows(AnnotationListContent(), *notes)
            val hidden = EngineBench(this).rows(AnnotationListContent(isOpeningPanel = false), *notes)

            assertEquals(listOf(PanelKey("cpu"), null, null), shown.map { it.panel })
            assertEquals(listOf(null, null, null), hidden.map { it.panel })
        }

    @Test
    fun `an answer that Grafana refuses is an error and not an empty list`() =
        runTest {
            val bench = EngineBench(this)
            bench.annotations.listed = Outcome.Failure(StackError.NotFound)

            assertEquals(PanelState.Failed(StackError.NotFound), bench.show(AnnotationListContent()))
        }

    private fun note(
        dashboard: String? = "node",
        panel: Long? = null,
        end: Instant? = null,
    ) = ChartEvent.Annotation(
        start = NOTE,
        end = end,
        text = "Release",
        tags = listOf("deploy"),
        color = "red",
        dashboardUid = dashboard,
        panelId = panel,
    )

    private fun windowOf(
        start: Instant,
        end: Instant,
    ): TimeWindow = TimeRange(start, end).toWindow()

    private fun dashboardWith(content: AnnotationListContent) =
        dashboard(
            rowOf(panel("list").copy(content = content), panel("cpu").copy(id = 4)),
            variables = listOf("host" to "alpha", "nothing" to "").map { (name, value) -> textbox(name, value) },
        )

    private fun textbox(
        name: String,
        value: String,
    ) = Variable.Textbox(name = name, label = null, isHidden = false, saved = chosen(value))

    private suspend fun EngineBench.show(content: AnnotationListContent): PanelState =
        viewer.panels(viewOf(resolve(dashboardWith(content)), "list")).last().getValue(PanelKey("list"))

    private suspend fun EngineBench.rows(
        content: AnnotationListContent,
        vararg notes: ChartEvent.Annotation,
    ): List<AnnotationItems.Row> {
        annotations.listed = Outcome.Success(notes.toList())
        val state = show(content)
        check(state is PanelState.Ready) { "The panel has the state $state" }
        return requireNotNull(state.data.items as? AnnotationItems).rows
    }
}
