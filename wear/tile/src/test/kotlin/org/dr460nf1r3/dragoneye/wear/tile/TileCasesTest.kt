package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.testing.LayoutElementAssertionsProvider
import androidx.wear.protolayout.testing.hasText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import org.dr460nf1r3.dragoneye.testing.fakes.ALL_CLEAR
import org.dr460nf1r3.dragoneye.testing.fakes.WATCH_CASES
import org.dr460nf1r3.dragoneye.testing.fakes.WatchCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/** The tile and the complication in each state of the data. `AppCasesTest` has the same cases for the app. */
@RunWith(ParameterizedRobolectricTestRunner::class)
class TileCasesTest(
    private val case: WatchCase,
) {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val glance = case.data.toGlance(case.now)

    @Test
    fun `the tile only says what the watch knows`() {
        val entries = context.tileFor(glance).first.entries()
        val now = LayoutElementAssertionsProvider(entries.first().root())

        case.says?.let { now.onElement(hasText(it)).assertExists() }
        if (case.says != ALL_CLEAR) now.onElement(hasText(ALL_CLEAR)).assertDoesNotExist()
        if (entries.size > 1) {
            val later = LayoutElementAssertionsProvider(entries.last().root())
            later.onElement(hasText(ALL_CLEAR)).assertDoesNotExist()
        }
    }

    @Test
    fun `the complication only says what the watch knows`() {
        val timeline = alertsComplication(context, glance)
        val later = timeline.defaultComplicationData as ShortTextComplicationData
        val now = timeline.timelineEntries.firstOrNull()?.complicationData as? ShortTextComplicationData ?: later

        case.says?.let { assertEquals(it, now.description()) }
        assertEquals("a zero", case.says == ALL_CLEAR, now.number() == "0")
        assertTrue("a zero after the end", later.number().trimEnd('?') != "0")
    }

    private fun ShortTextComplicationData.number() = text.getTextAt(context.resources, case.now).toString()

    private fun ShortTextComplicationData.description() =
        checkNotNull(contentDescription).getTextAt(context.resources, case.now).toString()

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases() = WATCH_CASES
    }
}
