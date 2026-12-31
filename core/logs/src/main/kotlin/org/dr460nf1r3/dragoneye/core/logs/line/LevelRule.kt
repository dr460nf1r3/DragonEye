package org.dr460nf1r3.dragoneye.core.logs.line

import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import java.util.Locale

private const val DETECTED_LEVEL = "detected_level"
private const val LEVEL = "level"

/**
 * The level from the labels, or null without a known one. The label `detected_level` decides alone if the line has it.
 * Ported from public/app/features/logs/logsModel.ts of Grafana 13.4.0 (AGPL-3.0-only). The text of a line never
 * counts, which is also the default of Grafana.
 */
public val LogLine.level: LogLevel?
    get() = (label(DETECTED_LEVEL) ?: label(LEVEL))?.let(::logLevelOf)

/** The value from the three groups of labels, the ones of a parser first. */
public fun LogLine.label(name: String): String? = parsed[name] ?: metadata[name] ?: stream.labels[name]

/** Ported from public/app/features/logs/utils.ts of Grafana 13.4.0 (AGPL-3.0-only). */
public fun logLevelOf(name: String): LogLevel? = LEVEL_NAMES[name.lowercase(Locale.ROOT)]

/** Ported from packages/grafana-data/src/types/logs.ts of Grafana 13.4.0 (Apache-2.0). */
internal val LEVEL_NAMES =
    mapOf(
        "emerg" to LogLevel.CRITICAL,
        "emergency" to LogLevel.CRITICAL,
        "fatal" to LogLevel.CRITICAL,
        "alert" to LogLevel.CRITICAL,
        "crit" to LogLevel.CRITICAL,
        "critical" to LogLevel.CRITICAL,
        "warn" to LogLevel.WARNING,
        "warning" to LogLevel.WARNING,
        "err" to LogLevel.ERROR,
        "eror" to LogLevel.ERROR,
        "error" to LogLevel.ERROR,
        "info" to LogLevel.INFO,
        "information" to LogLevel.INFO,
        "informational" to LogLevel.INFO,
        "notice" to LogLevel.INFO,
        "dbug" to LogLevel.DEBUG,
        "debug" to LogLevel.DEBUG,
        "trace" to LogLevel.TRACE,
        "0" to LogLevel.CRITICAL,
        "1" to LogLevel.CRITICAL,
        "2" to LogLevel.CRITICAL,
        "3" to LogLevel.ERROR,
        "4" to LogLevel.WARNING,
        "5" to LogLevel.INFO,
        "6" to LogLevel.INFO,
        "7" to LogLevel.DEBUG,
    )
