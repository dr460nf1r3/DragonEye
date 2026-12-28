package org.dr460nf1r3.dragoneye.relay

import java.time.temporal.ChronoUnit

private const val NOTHING = "-"
private const val GAP = "  "

/** The users for the terminal of the operator, with a head and one line for each. */
internal fun List<UserSummary>.toTable(limits: DeviceLimits): String {
    val head = listOf("NAME", "LOGIN", "GROUPS", "MATCHERS", "DEVICES", "LAST REQUEST")
    val rows = listOf(head) + map { it.toRow(limits) }
    val widths = head.indices.map { column -> rows.maxOf { it[column].length } }
    return rows.joinToString(separator = "\n") { row ->
        row.zip(widths) { cell, width -> cell.padEnd(width) }.joinToString(GAP).trimEnd()
    }
}

private fun UserSummary.toRow(limits: DeviceLimits): List<String> =
    listOf(
        user.name,
        user.login.name.lowercase(),
        user.limits.groups.toCell(),
        user.limits.matchers.toCell(),
        "$devices/${limits.limitOf(user)}",
        seenAt?.truncatedTo(ChronoUnit.SECONDS)?.toString() ?: NOTHING,
    )

private fun List<Any>.toCell(): String = joinToString().ifEmpty { NOTHING }
