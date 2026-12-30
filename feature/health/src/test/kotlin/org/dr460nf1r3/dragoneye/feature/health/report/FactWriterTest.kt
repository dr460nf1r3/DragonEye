package org.dr460nf1r3.dragoneye.feature.health.report

import org.dr460nf1r3.dragoneye.core.health.ConfigurationReload
import org.dr460nf1r3.dragoneye.core.health.HealthProblem
import org.dr460nf1r3.dragoneye.core.ui.time.TimeText
import org.dr460nf1r3.dragoneye.feature.health.NOW
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class FactWriterTest {
    @Test
    fun `the age of a configuration is correct inside a German sentence`() {
        assertEquals("Geladen: vor 3 Tagen", configuration(isSuccessful = true, days = 3))
        assertEquals("Geladen: gestern", configuration(isSuccessful = true, days = 1))

        val refused = "Das letzte Neuladen ist fehlgeschlagen. Der Dienst verwendet noch die alte Konfiguration"
        assertEquals("$refused (geladen: vor 3 Tagen).", configuration(isSuccessful = false, days = 3))
        assertEquals("$refused (geladen: 30. Mai 2026).", configuration(isSuccessful = false, days = 10))
    }

    private fun configuration(
        isSuccessful: Boolean,
        days: Long,
    ): String {
        val context = RuntimeEnvironment.getApplication()
        val times = TimeText(context.resources, ZoneOffset.UTC, is24Hour = true)
        val writer = FactWriter(problems = emptyList(), HealthText(context, times, NOW))
        val reload = ConfigurationReload(isSuccessful = isSuccessful, loadedAt = NOW - Duration.ofDays(days))
        return writer.configuration(reload, HealthProblem.GRAFANA_FAILS).value
    }
}
