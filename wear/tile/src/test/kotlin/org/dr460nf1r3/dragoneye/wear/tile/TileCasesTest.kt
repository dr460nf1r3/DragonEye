package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.testing.LayoutElementAssertionsProvider
import androidx.wear.protolayout.testing.hasText
import androidx.wear.watchface.complications.data.ComplicationType
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.testing.fakes.ALL_CLEAR
import org.dr460nf1r3.dragoneye.testing.fakes.WATCH_CASES
import org.dr460nf1r3.dragoneye.testing.fakes.WatchCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

/**
 * The tile and the complication in each state of the data. `AppCasesTest` has the same cases for the app. Each case
 * with counts has one critical alert.
 */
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
    fun `each type of the complication only says what the watch knows`() {
        TYPES.forEach { type ->
            val timeline = checkNotNull(alertsComplication(context, type, glance))
            val later = timeline.defaultComplicationData
            val now = timeline.timelineEntries.firstOrNull()?.complicationData ?: later

            assertEquals(type, now.type)
            assertShows(expected(), now.shownIn(context), type)
            assertNotEquals("good news after the end", ComplicationIcon.CHECK, later.shownIn(context).icon)
        }
    }

    private fun assertShows(
        expected: Expected,
        shown: ShownComplication,
        type: ComplicationType,
    ) {
        assertEquals(expected.icon, shown.icon)
        if (type == ComplicationType.LONG_TEXT) {
            assertEquals(case.says ?: "${expected.number} critical", shown.text)
            assertEquals(expected.title, shown.title)
        } else {
            assertEquals(expected.number, shown.text)
        }
        assertEquals(setOf(expected.ring).takeIf { type == ComplicationType.WEIGHTED_ELEMENTS }, shown.parts?.keys)
        val says = case.says
        if (says == null) assertTrue("1 active alert" in shown.description) else assertEquals(says, shown.description)
    }

    private fun expected(): Expected {
        val overview = glance.now
        return when (case.says) {
            ALL_CLEAR -> {
                Expected(number = "0", icon = ComplicationIcon.CHECK, ring = Severity.OK)
            }

            null -> {
                Expected(
                    number = if (overview.doubt == null) "1" else "1?",
                    icon = ComplicationIcon.EYE,
                    ring = if (overview.isOld) Severity.NEUTRAL else Severity.CRITICAL,
                    title = if (overview.isOld) "Old data" else overview.worst?.name,
                )
            }

            else -> {
                val hasContent = case.says in setOf("Old data", "Not all alerts")
                val icon = if (hasContent) ComplicationIcon.EYE else ComplicationIcon.NO_PHONE
                Expected(number = "–", icon = icon, ring = Severity.NEUTRAL)
            }
        }
    }

    private data class Expected(
        val number: String,
        val icon: ComplicationIcon,
        val ring: Severity,
        val title: String? = null,
    )

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun cases() = WATCH_CASES
    }
}
