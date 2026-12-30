package org.dr460nf1r3.dragoneye.core.look

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AlertLookTest {
    @Test
    fun `each severity has its own mark and word`() {
        val looks =
            AlertSeverity.entries.map { it.look to RuntimeEnvironment.getApplication().getString(it.title) }

        val expected =
            listOf(
                Severity.CRITICAL to "Critical",
                Severity.WARNING to "Warning",
                Severity.INFO to "Info",
                Severity.NEUTRAL to "Other",
            )
        assertEquals(expected, looks)
    }

    @Test
    @Config(qualifiers = "de")
    fun `each severity has a word next to its count`() {
        val resources = RuntimeEnvironment.getApplication().resources
        val counts = listOf(1, 2).map { count -> count to count.toString() } + (1_000 to "999+")

        val texts =
            counts.map { (count, text) ->
                AlertSeverity.entries.map { resources.getQuantityString(it.counted, count, text) }
            }

        val expected =
            listOf(
                listOf("1 kritisch", "1 Warnung", "1 Info", "1 anderer"),
                listOf("2 kritisch", "2 Warnungen", "2 Infos", "2 andere"),
                listOf("999+ kritisch", "999+ Warnungen", "999+ Infos", "999+ andere"),
            )
        assertEquals(expected, texts)
    }
}
