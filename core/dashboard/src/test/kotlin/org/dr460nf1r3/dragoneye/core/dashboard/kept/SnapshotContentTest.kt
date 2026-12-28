package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.LAST_HOUR
import org.dr460nf1r3.dragoneye.core.dashboard.START
import org.dr460nf1r3.dragoneye.core.dashboard.dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.dashboard.panel
import org.dr460nf1r3.dragoneye.core.dashboard.periodOf
import org.dr460nf1r3.dragoneye.core.dashboard.result
import org.dr460nf1r3.dragoneye.core.dashboard.rowOf
import org.junit.Assert.assertEquals
import org.junit.Test

class SnapshotContentTest {
    @Test
    fun `leaves out only the panels that do not fit`() {
        val large = frame(*Array(4_000) { "column $it" })
        val snapshot =
            snapshotOf(panel("first") to result(1.0), panel("large") to large, panel("last") to result(2.0))
        val small = snapshot.withoutTooLarge(limit = 150_000)

        assertEquals(setOf(PanelKey("first"), PanelKey("last")), small.panels.keys)
        assertEquals(mapOf(PanelKey("large") to Omission.TOO_LARGE), small.omitted)
        assertEquals(snapshot, snapshot.withoutTooLarge())
    }

    private fun frame(vararg columns: String): PanelData {
        val texts = Column.Texts(listOf("text"))
        val fields = columns.map { Field(name = it, labels = emptyMap(), displayName = null, column = texts) }
        return PanelData(listOf(Frame(refId = "A", name = null, fields = fields)), errors = emptyMap())
    }

    private fun snapshotOf(vararg panels: Pair<Panel, PanelData>): DashboardSnapshot {
        val range = periodOf(start = START.minusSeconds(3_600), end = START)
        val source = dashboard(rowOf(*panels.map { it.first }.toTypedArray()), isStarred = true)
        return DashboardSnapshot(
            takenAt = START,
            resolved = ResolvedDashboard(source, variables = emptyList(), rows = source.rows),
            window = LAST_HOUR,
            range = range,
            panels = panels.associate { (panel, data) -> panel.key to SnapshotPanel(data, range, START) },
        )
    }
}
