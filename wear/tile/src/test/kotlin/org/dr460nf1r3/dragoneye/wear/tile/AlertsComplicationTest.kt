package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceService
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val COUNTED = "2 critical, 128 warning, 4 info, 1 other"
private val RING = ComplicationType.WEIGHTED_ELEMENTS
private val SHORT = ComplicationType.SHORT_TEXT
private val LONG = ComplicationType.LONG_TEXT

@RunWith(RobolectricTestRunner::class)
class AlertsComplicationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `each type says that the counts are old`() {
        TYPES.forEach { type ->
            assertEquals("135 active alerts. $COUNTED", shown(type, COUNTS.now).description.removePrefix("DiskFull. "))
            assertEquals("135 active alerts. $COUNTED. Old data", shown(type, COUNTS.end).description)
        }
    }

    @Test
    fun `the system asks again, because nothing else marks data that becomes old`() {
        val service = ComponentName(context, AlertsComplicationService::class.java)
        val data = context.packageManager.getServiceInfo(service, PackageManager.GET_META_DATA).metaData

        assertEquals(600, data.getInt(ComplicationDataSourceService.METADATA_KEY_UPDATE_PERIOD_SECONDS))
    }

    @Test
    fun `the ring has a part for each severity, and an old one is grey`() {
        val current = shown(RING, COUNTS.now)
        val old = shown(RING, COUNTS.end)
        val parts = checkNotNull(current.parts)

        assertEquals("135", current.text)
        assertEquals(ComplicationIcon.EYE, current.icon)
        assertEquals(
            listOf(Severity.CRITICAL, Severity.WARNING, Severity.INFO, Severity.NEUTRAL),
            parts.keys.toList(),
        )
        assertEquals(128f, parts.getValue(Severity.WARNING))
        assertEquals("135?", old.text)
        assertEquals(setOf(Severity.NEUTRAL), old.parts?.keys)
    }

    @Test
    fun `one critical alert of 300 stays visible in the ring`() {
        val counts = mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 299)

        val parts = checkNotNull(shown(RING, watchAlerts(alerts = null, counts).glance().now).parts)

        assertTrue("$parts", parts.getValue(Severity.CRITICAL) / parts.values.sum() > 0.06f)
        assertEquals(299f, parts.getValue(Severity.WARNING))
    }

    @Test
    fun `current counts next to an unknown profile keep their colours`() {
        assertEquals(
            ShownComplication(
                text = "1?",
                description = "1 active alert. 1 critical. Signed out",
                icon = ComplicationIcon.EYE,
                parts = mapOf(Severity.CRITICAL to 1f),
            ),
            shown(RING, PART.now),
        )
        assertEquals("1? critical", shown(LONG, PART.now).text)
    }

    @Test
    fun `the wide type has the worst alert, but no old one`() {
        val current = shown(LONG, COUNTS.now)
        val old = shown(LONG, COUNTS.end)

        assertEquals(
            ShownComplication(
                title = "DiskFull",
                text = COUNTED,
                description = "DiskFull. 135 active alerts. $COUNTED",
                icon = ComplicationIcon.EYE,
            ),
            current,
        )
        assertEquals("Old data", old.title)
        assertEquals("2? critical, 128? warning, 4? info, 1? other", old.text)
    }

    @Test
    fun `the app lock leaves only the counts`() {
        val locked = shown(LONG, watchAlerts(alerts = null).glance().now)

        assertNull(locked.title)
        assertEquals(COUNTED, locked.text)
        assertEquals("135 active alerts. $COUNTED", locked.description)
    }

    @Test
    fun `an alert without a name says so`() {
        val nameless = watchAlerts(listOf(SAMPLE_WATCH_ALERT.copy(name = null))).glance()

        assertEquals("Alert without a name", shown(LONG, nameless.now).title)
    }

    @Test
    @Config(qualifiers = GERMAN)
    fun `the counts are german`() {
        assertEquals("2 kritisch, 128 Warnungen, 4 Infos, 1 anderer", shown(LONG, COUNTS.now).text)
    }

    @Test
    fun `a short text marks an old count and says why there is none`() {
        val old = watchAlerts(alerts = null).glance(LATER).now

        assertEquals("135?", shown(SHORT, old).text)
        assertEquals(
            ShownComplication(text = "–", description = "Nothing from the phone", icon = ComplicationIcon.NO_PHONE),
            shown(SHORT, glanceOf(WatchState.Missing).now),
        )
    }

    @Test
    fun `the count fits into the seven characters of a short text`() {
        val many = watchAlerts(alerts = null, SEVERAL.mapValues { 1_000 }).glance()

        assertEquals("999+?", shown(SHORT, many.end).text)
        assertEquals("999+ critical, 999+ warning, 999+ info, 999+ other", shown(LONG, many.now).text)
    }

    @Test
    fun `no alert is the good news, but only while it is current`() {
        val current = shown(RING, NOTHING.now)
        val old = shown(RING, NOTHING.end)

        assertEquals(
            ShownComplication(
                text = "0",
                description = "No active alerts",
                icon = ComplicationIcon.CHECK,
                parts = mapOf(Severity.OK to 1f),
            ),
            current,
        )
        assertEquals(
            ShownComplication(
                text = "–",
                description = "Old data",
                icon = ComplicationIcon.EYE,
                parts = mapOf(Severity.NEUTRAL to 1f),
            ),
            old,
        )
    }

    @Test
    fun `a type that the manifest does not have gets nothing`() {
        assertNull(alertsComplication(context, ComplicationType.SMALL_IMAGE, COUNTS.now))
    }

    @Test
    fun `the list of the complications has an example of each type`() {
        val service = Robolectric.buildService(AlertsComplicationService::class.java).get()

        TYPES.forEach { type -> assertEquals(type, service.getPreviewData(type)?.type) }
        assertNull(service.getPreviewData(ComplicationType.SMALL_IMAGE))
    }

    private fun shown(
        type: ComplicationType,
        overview: WatchOverview,
    ) = checkNotNull(alertsComplication(context, type, overview)).shownIn(context)
}
