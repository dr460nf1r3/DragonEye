package org.dr460nf1r3.dragoneye.core.logs.line

import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * Ported from public/app/features/logs/utils.test.ts and public/app/features/logs/logsModel.test.ts of Grafana 13.4.0
 * (AGPL-3.0-only). The unknown and the unspecified level of Grafana are both null here.
 */
class LevelRuleTest {
    @Test
    fun `a level is found in small and in capital letters`() {
        assertEquals(LogLevel.INFO, logLevelOf("info"))
        assertEquals(LogLevel.INFO, logLevelOf("INFO"))
    }

    @Test
    fun `a number is a level of syslog`() {
        val levels = (0..8).map { logLevelOf("$it") }

        val expected =
            listOf(
                LogLevel.CRITICAL,
                LogLevel.CRITICAL,
                LogLevel.CRITICAL,
                LogLevel.ERROR,
                LogLevel.WARNING,
                LogLevel.INFO,
                LogLevel.INFO,
                LogLevel.DEBUG,
                null,
            )
        assertEquals(expected, levels)
    }

    @Test
    fun `an unknown, an empty and an unexpected name are no level`() {
        assertEquals(listOf(null, null, null), listOf("unknown", "", "loud").map(::logLevelOf))
    }

    @Test
    fun `each name of Grafana has its level`() {
        val names =
            mapOf(
                LogLevel.CRITICAL to listOf("emerg", "emergency", "fatal", "alert", "crit", "critical"),
                LogLevel.ERROR to listOf("err", "eror", "error"),
                LogLevel.WARNING to listOf("warn", "warning"),
                LogLevel.INFO to listOf("info", "information", "informational", "notice"),
                LogLevel.DEBUG to listOf("dbug", "debug"),
                LogLevel.TRACE to listOf("trace"),
            )

        names.forEach { (level, words) -> words.forEach { assertEquals(it, level, logLevelOf(it)) } }
    }

    @Test
    fun `a text that only starts with a number is no level`() {
        assertEquals(listOf(null, null, null, null), listOf("1abcd", "07", " 3", "-1").map(::logLevelOf))
    }

    @Test
    fun `the detected level goes before the level`() {
        val line = line(stream = mapOf("detected_level" to "error", "level" to "2", "job" to "grafana"))

        assertEquals(LogLevel.ERROR, line.level)
    }

    @Test
    fun `the detected level of the metadata goes before the level of the stream`() {
        val line = line(stream = mapOf("level" to "info"), metadata = mapOf("detected_level" to "error"))

        assertEquals(LogLevel.ERROR, line.level)
    }

    @Test
    fun `a line without a detected level has the level of its stream, metadata or parser`() {
        val level = mapOf("level" to "warn")

        val lines = listOf(line(stream = level), line(metadata = level), line(parsed = level))

        assertEquals(List(3) { LogLevel.WARNING }, lines.map { it.level })
    }

    @Test
    fun `a detected level without a known name also hides the level, as in Grafana`() {
        val line = line(stream = mapOf("level" to "error"), metadata = mapOf("detected_level" to "unknown"))

        assertEquals(null, line.level)
    }

    @Test
    fun `the text of a line never gives a level`() {
        assertEquals(null, line(text = "level=error ERROR panic").level)
    }

    private fun line(
        text: String = "",
        stream: Map<String, String> = emptyMap(),
        metadata: Map<String, String> = emptyMap(),
        parsed: Map<String, String> = emptyMap(),
    ) = LogLine(time = Instant.EPOCH, text = text, stream = LogStream(stream), metadata = metadata, parsed = parsed)
}
