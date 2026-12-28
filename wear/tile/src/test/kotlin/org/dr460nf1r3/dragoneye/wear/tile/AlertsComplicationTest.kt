package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.look.icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlertsComplicationTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `a current count becomes an old one by itself`() {
        val timeline = alertsComplication(context, COUNTS)
        val current = timeline.timelineEntries.single()

        assertEquals(COUNTS.currentUntil, current.validity.end)
        assertEquals(
            Shown(text = "135", description = "135 active alerts", mark = Severity.CRITICAL),
            current.complicationData.shown(),
        )
        assertEquals(
            Shown(text = "135?", description = "135 active alerts, old data", mark = Severity.NEUTRAL),
            timeline.defaultComplicationData.shown(),
        )
    }

    @Test
    fun `an old count and a message have one content`() {
        val old = alertsComplication(context, COUNTS.copy(currentUntil = null))
        val message = alertsComplication(context, Glance.Message(R.string.tile_missing))

        assertTrue(old.timelineEntries.isEmpty())
        assertEquals("135?", old.defaultComplicationData.shown().text)
        assertTrue(message.timelineEntries.isEmpty())
        assertEquals(
            Shown(text = "–", description = "Nothing from the phone", mark = Severity.NEUTRAL),
            message.defaultComplicationData.shown(),
        )
    }

    @Test
    fun `the count fits into the seven characters of a short text`() {
        val many = COUNTS.copy(active = COUNTS.active.mapValues { 1_000 })

        assertEquals("999+?", alertsComplication(context, many).defaultComplicationData.shown().text)
    }

    @Test
    fun `no alert is the good news`() {
        val none = alertsComplication(context, COUNTS.copy(active = emptyMap(), worst = null))

        assertEquals(
            Shown(text = "0", description = "0 active alerts", mark = Severity.OK),
            none.timelineEntries
                .single()
                .complicationData
                .shown(),
        )
    }

    private fun ComplicationData.shown(): Shown {
        val data = this as ShortTextComplicationData
        val icon = data.monochromaticImage?.run { image.resId }
        return Shown(
            text = data.text.getTextAt(context.resources, READ_AT).toString(),
            description = checkNotNull(data.contentDescription).getTextAt(context.resources, READ_AT).toString(),
            mark = Severity.entries.find { it.icon == icon },
        )
    }

    private data class Shown(
        val text: String,
        val description: String,
        val mark: Severity?,
    )
}
