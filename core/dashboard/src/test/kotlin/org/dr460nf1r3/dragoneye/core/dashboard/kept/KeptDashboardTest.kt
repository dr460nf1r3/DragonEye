package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.EACH_PANEL
import org.dr460nf1r3.dragoneye.core.dashboard.EACH_VARIABLE
import org.dr460nf1r3.dragoneye.core.dashboard.LINKS
import org.dr460nf1r3.dragoneye.core.dashboard.RESOLVED_LINKS
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.EventNotice
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Row
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

class KeptDashboardTest {
    private val takenAt = Instant.parse("2026-12-26T12:00:00Z")

    @Test
    fun `reads back each type of variable, panel and option`() {
        val snapshot = snapshotOf(PanelData(frames = emptyList(), errors = mapOf("A" to "parse error")))

        assertEquals(snapshot, KEPT_DASHBOARD.decode(KEPT_DASHBOARD.encode(snapshot)))
    }

    @Test
    fun `reads back a result with missing, infinite and undefined values`() {
        val inner = Frame(refId = "A", name = "inner", fields = emptyList(), value = 1.5)
        val fields =
            listOf(
                Column.Times(listOf(1_766_750_400_000, null)),
                Column.Numbers(listOf(Double.NaN, null, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.5)),
                Column.Texts(listOf("up", null)),
                Column.Booleans(listOf(true, null)),
                Column.Nested(listOf(listOf(inner), null)),
            ).map { column ->
                Field(
                    name = "Value",
                    labels = mapOf("job" to "node"),
                    displayName = "node",
                    column = column,
                    options = FieldOptions(unit = "s", hasOwnRange = true),
                )
            }
        val frame = Frame(refId = "A", name = null, fields = fields, type = Frame.Type.HEATMAP_ROWS)
        val snapshot = snapshotOf(PanelData(listOf(frame), emptyMap(), unsupportedTransformations = listOf("spatial")))

        assertEquals(snapshot, KEPT_DASHBOARD.decode(KEPT_DASHBOARD.encode(snapshot)))
    }

    @Test
    fun `reads back the rows of a list`() {
        val entry = DashboardItems.Entry(uid = "node", title = "Node", folder = "Linux")
        val items =
            DashboardItems(
                listOf(
                    DashboardItems.Section(DashboardItems.Kind.STARRED, listOf(entry, entry.copy(folder = null))),
                    DashboardItems.Section(DashboardItems.Kind.RECENT, dashboards = null),
                ),
            )
        val snapshot = snapshotOf(PanelData(frames = emptyList(), errors = emptyMap(), items = items))

        assertEquals(snapshot, KEPT_DASHBOARD.decode(KEPT_DASHBOARD.encode(snapshot)))
    }

    @Test
    fun `reads back the events without what the snapshot must not keep`() {
        val note =
            ChartEvent.Annotation(
                start = takenAt,
                end = takenAt.plusSeconds(60),
                text = "Deployment",
                tags = listOf("deploy"),
                color = "red",
                title = "Release",
                id = 7_001,
                dashboardUid = "private-uid",
                panelId = 7_002,
                author = "grisu",
            )
        val alert =
            ChartEvent.AlertState(
                start = takenAt,
                end = takenAt,
                name = "TargetDown",
                severity = "critical",
                isFiring = true,
                labels = mapOf("instance" to "missing:9100"),
                expression = "up == 0",
                isStartKnown = false,
                isActive = true,
            )
        val plain = snapshotOf(PanelData(frames = emptyList(), errors = emptyMap()))

        val text = KEPT_DASHBOARD.encode(plain.copy(events = mapOf(PanelKey("1") to listOf(note, alert))))

        val expected =
            listOf(
                note.copy(id = null, dashboardUid = null, panelId = null, author = null),
                alert.copy(labels = emptyMap(), expression = ""),
            )
        assertEquals(mapOf(PanelKey("1") to expected), KEPT_DASHBOARD.decode(text).events)
        val leaked = listOf("grisu", "private-uid", "7001", "7002", "missing:9100", "up == 0").filter { it in text }
        assertEquals(emptyList<String>(), leaked)
    }

    @Test
    fun `reads back what the events do not show`() {
        val notices =
            listOf(
                EventNotice.Unsupported("Tickets"),
                EventNotice.Limited("Notes", limit = 100),
                EventNotice.Unfiltered("Outages"),
                EventNotice.AlertsIncomplete,
            )
        val snapshot = snapshotOf(PanelData(emptyList(), emptyMap())).copy(eventNotices = notices)

        assertEquals(notices, KEPT_DASHBOARD.decode(KEPT_DASHBOARD.encode(snapshot)).eventNotices)
    }

    @Test
    fun `reads a snapshot of a version without annotations`() {
        val snapshot = snapshotOf(PanelData(frames = emptyList(), errors = emptyMap()))
        val text = KEPT_DASHBOARD.encode(snapshot)

        assertFalse("events" in text || "eventNotices" in text || "annotations" in text || "annotationRights" in text)
        assertEquals(snapshot, KEPT_DASHBOARD.decode(text))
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
        val range = TimeRange(start = takenAt.minusSeconds(900), end = takenAt)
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
            window = dashboard.window,
            range = range,
            panels = mapOf(EACH_PANEL.first().key to SnapshotPanel(result, range, takenAt)),
        )
    }
}
