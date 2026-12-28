package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotPanel
import org.dr460nf1r3.dragoneye.core.kept.LARGEST_ENTRY

private const val LOGS = "logs"

// The commas, the names and the omissions around the panels.
private const val RESERVE = 64 * 1024

// Loki names the columns of a line in these two ways, also for a panel of another type.
private val LINE_COLUMNS = listOf(setOf("Line", "tsNs"), setOf("body", "timestamp"))

private val JSON = Json { allowSpecialFloatingPointValues = true }

internal val Panel.isLogs: Boolean get() = (content as? PanelContent.Unsupported)?.typeName == LOGS

/** Without a log line, and without the panels that do not fit into [limit] bytes. The first panels win. */
internal fun DashboardSnapshot.withoutOmitted(limit: Int = LARGEST_ENTRY): DashboardSnapshot {
    val panelsInOrder = resolved.rows.flatMap { it.panels }
    val omissions = omitted.toMutableMap()
    val rest = panels.toMutableMap()
    var space = limit - RESERVE - sizeOf(JSON.encodeToString(resolved))
    panelsInOrder.forEach { panel ->
        val result = panels[panel.key]
        val size = result?.let { sizeOf(JSON.encodeToString(it)) } ?: 0
        val omission =
            when {
                panel.isLogs || result?.hasLogLines() == true -> Omission.LOG_LINES
                size > space -> Omission.TOO_LARGE
                else -> null
            }
        if (omission == null) {
            space -= size
        } else {
            omissions[panel.key] = omission
            rest -= panel.key
        }
    }
    return copy(panels = rest, omitted = omissions)
}

private fun sizeOf(text: String) = text.encodeToByteArray().size

private fun SnapshotPanel.hasLogLines(): Boolean = data.frames.any(Frame::hasLogLines)

private fun Frame.hasLogLines(): Boolean {
    val names = fields.mapTo(mutableSetOf()) { it.name }
    return fields.any { it.column is Column.Texts } && LINE_COLUMNS.any(names::containsAll)
}
