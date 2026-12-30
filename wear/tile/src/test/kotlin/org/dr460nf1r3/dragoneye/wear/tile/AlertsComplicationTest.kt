package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.look.Severity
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
    fun `each type changes to the old counts by itself`() {
        TYPES.forEach { type ->
            val timeline = timelineOf(type, COUNTS)
            val validity = timeline.timelineEntries.single().validity

            assertEquals(COUNTS.later.single().from, validity.end)
            assertEquals("135 active alerts. $COUNTED", timeline.first().description.removePrefix("DiskFull. "))
            assertEquals("135 active alerts. $COUNTED. Old data", timeline.last().description)
        }
    }

    @Test
    fun `the ring has a part for each severity, and an old one is grey`() {
        val timeline = timelineOf(RING, COUNTS)
        val parts = checkNotNull(timeline.first().parts)

        assertEquals("135", timeline.first().text)
        assertEquals(ComplicationIcon.EYE, timeline.first().icon)
        assertEquals(
            listOf(Severity.CRITICAL, Severity.WARNING, Severity.INFO, Severity.NEUTRAL),
            parts.keys.toList(),
        )
        assertEquals(128f, parts.getValue(Severity.WARNING))
        assertEquals("135?", timeline.last().text)
        assertEquals(setOf(Severity.NEUTRAL), timeline.last().parts?.keys)
    }

    @Test
    fun `one critical alert of 300 stays visible in the ring`() {
        val counts = mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 299)

        val parts = checkNotNull(timelineOf(RING, watchAlerts(alerts = null, counts).glance()).first().parts)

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
            timelineOf(RING, PART).first(),
        )
        assertEquals("1? critical", timelineOf(LONG, PART).first().text)
    }

    @Test
    fun `the wide type has the worst alert, but no old one`() {
        val timeline = timelineOf(LONG, COUNTS)

        assertEquals(
            ShownComplication(
                title = "DiskFull",
                text = COUNTED,
                description = "DiskFull. 135 active alerts. $COUNTED",
                icon = ComplicationIcon.EYE,
            ),
            timeline.first(),
        )
        assertEquals("Old data", timeline.last().title)
        assertEquals("2? critical, 128? warning, 4? info, 1? other", timeline.last().text)
    }

    @Test
    fun `the app lock leaves only the counts`() {
        val locked = timelineOf(LONG, watchAlerts(alerts = null).glance()).first()

        assertNull(locked.title)
        assertEquals(COUNTED, locked.text)
        assertEquals("135 active alerts. $COUNTED", locked.description)
    }

    @Test
    fun `an alert without a name says so`() {
        val nameless = watchAlerts(listOf(SAMPLE_WATCH_ALERT.copy(name = null))).glance()

        assertEquals("Alert without a name", timelineOf(LONG, nameless).first().title)
    }

    @Test
    @Config(qualifiers = GERMAN)
    fun `the counts are german`() {
        assertEquals("2 kritisch, 128 Warnungen, 4 Infos, 1 anderer", timelineOf(LONG, COUNTS).first().text)
    }

    @Test
    fun `an old count and a message have one content`() {
        val old = timelineOf(SHORT, watchAlerts(alerts = null).glance(LATER))
        val message = timelineOf(SHORT, glanceOf(WatchState.Missing))

        assertTrue(old.timelineEntries.isEmpty())
        assertEquals("135?", old.last().text)
        assertTrue(message.timelineEntries.isEmpty())
        assertEquals(
            ShownComplication(text = "–", description = "Nothing from the phone", icon = ComplicationIcon.NO_PHONE),
            message.last(),
        )
    }

    @Test
    fun `the count fits into the seven characters of a short text`() {
        val many = watchAlerts(alerts = null, SEVERAL.mapValues { 1_000 }).glance()

        assertEquals("999+?", timelineOf(SHORT, many).last().text)
        assertEquals("999+ critical, 999+ warning, 999+ info, 999+ other", timelineOf(LONG, many).first().text)
    }

    @Test
    fun `no alert is the good news, but only while it is current`() {
        val none = timelineOf(RING, NOTHING)

        assertEquals(
            ShownComplication(
                text = "0",
                description = "No active alerts",
                icon = ComplicationIcon.CHECK,
                parts = mapOf(Severity.OK to 1f),
            ),
            none.first(),
        )
        assertEquals(
            ShownComplication(
                text = "–",
                description = "Old data",
                icon = ComplicationIcon.EYE,
                parts = mapOf(Severity.NEUTRAL to 1f),
            ),
            none.last(),
        )
    }

    @Test
    fun `a type that the manifest does not have gets nothing`() {
        assertNull(alertsComplication(context, ComplicationType.SMALL_IMAGE, COUNTS))
    }

    @Test
    fun `the list of the complications has an example of each type`() {
        val service = Robolectric.buildService(AlertsComplicationService::class.java).get()

        TYPES.forEach { type -> assertEquals(type, service.getPreviewData(type)?.type) }
        assertNull(service.getPreviewData(ComplicationType.SMALL_IMAGE))
    }

    private fun timelineOf(
        type: ComplicationType,
        glance: Glance,
    ) = checkNotNull(alertsComplication(context, type, glance))

    private fun ComplicationDataTimeline.first() =
        (timelineEntries.firstOrNull()?.complicationData ?: defaultComplicationData).shownIn(context)

    private fun ComplicationDataTimeline.last() = defaultComplicationData.shownIn(context)
}
