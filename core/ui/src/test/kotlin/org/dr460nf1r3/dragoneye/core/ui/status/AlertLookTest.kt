package org.dr460nf1r3.dragoneye.core.ui.status

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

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
}
