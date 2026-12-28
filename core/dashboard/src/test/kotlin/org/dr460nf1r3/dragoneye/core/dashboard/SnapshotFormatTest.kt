package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

class SnapshotFormatTest {
    private val takenAt = Instant.parse("2026-12-26T12:00:00Z")

    @Test
    fun `reads back each type of variable, panel and option`() {
        val snapshot = snapshotOf(PanelData(frames = emptyList(), errors = mapOf("A" to "parse error")))

        assertEquals(snapshot, SnapshotFormat.decode(SnapshotFormat.encode(snapshot)))
    }

    /** The file is from the version of the app that knew neither sections nor filters. */
    @Test
    fun `reads a snapshot of an older version`() {
        val file = checkNotNull(javaClass.getResource("/snapshot-without-sections.json")).readText()

        val resolved = SnapshotFormat.decode(file).resolved

        assertEquals(EACH_VARIABLE.take(OLD_VARIABLES), resolved.dashboard.variables)
        assertEquals(listOf("Panel 7"), resolved.rows.flatMap { it.panels }.map { it.title })
    }

    @Test
    fun `reads back a result with missing, infinite and undefined values`() {
        val fields =
            listOf(
                Column.Times(listOf(1_766_750_400_000, null)),
                Column.Numbers(listOf(Double.NaN, null, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.5)),
                Column.Texts(listOf("up", null)),
                Column.Booleans(listOf(true, null)),
            ).map { Field(name = "Value", labels = mapOf("job" to "node"), displayName = "node", column = it) }
        val snapshot = snapshotOf(PanelData(listOf(Frame(refId = "A", name = null, fields = fields)), emptyMap()))

        assertEquals(snapshot, SnapshotFormat.decode(SnapshotFormat.encode(snapshot)))
    }

    private fun snapshotOf(result: PanelData): DashboardSnapshot {
        val dashboard =
            Dashboard(
                uid = "node",
                title = "Node",
                window = TimeWindow(from = "now-15m", to = "now"),
                refresh = 10.seconds,
                timeZone = DashboardZone.Fixed("UTC"),
                variables = EACH_VARIABLE,
                rows =
                    listOf(
                        Row(
                            title = null,
                            isCollapsed = false,
                            repeat = "job",
                            panels = EACH_PANEL,
                            key = SectionKey("0"),
                            variables = EACH_VARIABLE.take(1),
                        ),
                    ),
                notices = setOf(DashboardNotice.SIMPLIFIED_SECTIONS),
                isStarred = true,
                links = LINKS,
            )
        val options = listOf(VariableOption(text = "node", value = "node"))
        val variables = listOf(ResolvedVariable(EACH_VARIABLE.first(), options, VariableValue.Chosen(options)))
        return DashboardSnapshot(
            takenAt = takenAt,
            resolved =
                ResolvedDashboard(
                    dashboard = dashboard,
                    variables = variables,
                    rows = dashboard.rows,
                    links = RESOLVED_LINKS,
                    sections = mapOf(SectionKey("0") to variables),
                    account =
                        Account(
                            userId = "1",
                            login = "a",
                            email = "a@b.test",
                            organizationId = "1",
                            organization = "X",
                        ),
                ),
            range = TimeRange(start = takenAt.minusSeconds(900), end = takenAt),
            panels = mapOf(PanelKey("1") to result),
        )
    }
}
