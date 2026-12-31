package org.dr460nf1r3.dragoneye.core.dashboard.kept

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.kept.LARGEST_ENTRY

// The commas, the names and the omissions around the panels.
private const val RESERVE = 64 * 1024

private val JSON = Json { allowSpecialFloatingPointValues = true }

/** Without the panels that do not fit into [limit] bytes. The events come first, then the first panels. */
internal fun DashboardSnapshot.withoutTooLarge(limit: Int = LARGEST_ENTRY): DashboardSnapshot {
    val panelsInOrder = resolved.rows.flatMap { it.panels }
    val omissions = omitted.toMutableMap()
    val rest = panels.toMutableMap()
    var space = limit - RESERVE - sizeOf(JSON.encodeToString(resolved))
    val eventSize = sizeOf(JSON.encodeToString(events)) + sizeOf(JSON.encodeToString(eventNotices))
    val hasEvents = eventSize <= space
    if (hasEvents) space -= eventSize
    panelsInOrder.forEach { panel ->
        val result = panels[panel.key]
        val size = result?.let { sizeOf(JSON.encodeToString(it)) } ?: 0
        if (size > space) {
            omissions[panel.key] = Omission.TOO_LARGE
            rest -= panel.key
        } else {
            space -= size
        }
    }
    return copy(
        panels = rest,
        omitted = omissions,
        events = if (hasEvents) events else emptyMap(),
        eventNotices = if (hasEvents) eventNotices else emptyList(),
    )
}

private fun sizeOf(text: String) = text.encodeToByteArray().size
