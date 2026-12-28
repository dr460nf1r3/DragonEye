package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.protolayout.testing.LayoutElementAssertionsProvider
import androidx.wear.protolayout.testing.hasContentDescription
import androidx.wear.protolayout.testing.hasText
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class AlertsTileTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `current counts become old by themselves`() {
        val (current, old) = entries(COUNTS)

        assertEquals(COUNTS.next?.run { from.toEpochMilli() }, current.validity?.endMillis)
        assertNull(old.validity)
        current.shows().onElement(hasText("DiskFull")).assertExists()
        current.shows().onElement(hasText("Old data")).assertDoesNotExist()
        old.shows().onElement(hasText("Old data")).assertExists()
    }

    @Test
    fun `old counts have only the old layout`() {
        val old = entries(watchAlerts(alerts = null).glance(LATER)).single()

        old.shows().onElement(hasText("Old data")).assertExists()
    }

    @Test
    fun `old data without an alert says one time that it is old`() {
        val old = LayoutElementAssertionsProvider(entries(NOTHING).last().root())

        old.onElement(hasText("Old data")).assertExists()
        assertEquals(1, "Old data".toRegex().findAll(entries(NOTHING).last().root().toString()).count())
    }

    @Test
    fun `TalkBack says the severity of each count`() {
        val tile = entries(COUNTS).first().shows()

        listOf("Critical: 2", "Warning: 128", "Info: 4", "Other: 1").forEach {
            tile.onElement(hasContentDescription(it)).assertExists()
        }
    }

    @Test
    fun `an alert without a name says so, and no alert is the good news`() {
        val unnamed = watchAlerts(listOf(SAMPLE_WATCH_ALERT.copy(name = null))).glance()

        entries(unnamed)
            .first()
            .shows()
            .onElement(hasText("Alert without a name"))
            .assertExists()
        entries(NOTHING)
            .first()
            .shows()
            .onElement(hasText("No active alerts"))
            .assertExists()
    }

    @Test
    fun `a count without end has a limit`() {
        val many = watchAlerts(alerts = null, SEVERAL.mapValues { 1_000 }).glance()

        entries(many)
            .first()
            .shows()
            .onElement(hasText("999+"))
            .assertExists()
    }

    @Test
    fun `the title is the profile of a phone with several`() {
        entries(COUNTS.copy(profile = "Home"))
            .first()
            .shows()
            .onElement(hasText("Home"))
            .assertExists()
        entries(COUNTS)
            .first()
            .shows()
            .onElement(hasText("Alerts"))
            .assertExists()
    }

    @Test
    fun `a message has one layout for all times, in the language of the watch`() {
        val german = Configuration(context.resources.configuration).apply { setLocale(Locale.GERMAN) }
        val glance = Glance(WatchState.Missing)

        val entry = entries(glance, context.createConfigurationContext(german)).single()

        assertNull(entry.validity)
        entry.shows().onElement(hasText("Nichts vom Smartphone")).assertExists()
    }

    private fun entries(
        glance: Glance,
        context: Context = this.context,
    ): List<TimelineEntry> = context.tileFor(glance).first.entries()

    private fun TimelineEntry.shows() = LayoutElementAssertionsProvider(root())
}
