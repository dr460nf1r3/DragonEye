package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.TimeZone

private val FIRST = LocalDate.of(2026, 6, 9)
private val LAST = LocalDate.of(2026, 6, 12)

/** The picker of Material has each day in UTC. In this zone, midnight in UTC is still the day before. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = PHONE)
class DateDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = TimeZone.getDefault()

    @Before
    fun moveWest() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
    }

    @After
    fun moveBack() {
        TimeZone.setDefault(zone)
    }

    @Test
    fun `the day stays the same without a choice`() {
        assertEquals(FIRST, dayAfter {})
    }

    @Test
    fun `gives the day that the user touched`() {
        assertEquals(LAST, dayAfter { tapDay("June 12, 2026") })
    }

    @Test
    fun `gives both days of a period`() {
        assertEquals(FIRST to LAST, periodOf(first = FIRST, last = LAST))
    }

    @Test
    fun `one day is also a period`() {
        assertEquals(FIRST to FIRST, periodOf(first = FIRST, last = null))
    }

    @Test
    fun `a period without a day cannot be confirmed`() {
        show { DateRangeDialog(title = "Days", first = null, last = null, onChoose = { _, _ -> }, onDismiss = {}) }

        compose.onNodeWithText("OK").assertIsNotEnabled()
    }

    private fun dayAfter(action: () -> Unit): LocalDate? {
        var chosen: LocalDate? = null
        show { DateDialog(date = FIRST, onChoose = { chosen = it }, onDismiss = {}) }
        action()
        compose.onNodeWithText("OK").performClick()
        return chosen
    }

    private fun periodOf(
        first: LocalDate?,
        last: LocalDate?,
    ): Pair<LocalDate, LocalDate>? {
        var chosen: Pair<LocalDate, LocalDate>? = null
        show {
            DateRangeDialog(
                title = "Days",
                first = first,
                last = last,
                onChoose = { start, end -> chosen = start to end },
                onDismiss = {},
            )
        }
        compose.onNodeWithText("OK").performClick()
        return chosen
    }

    private fun tapDay(date: String) {
        compose.onNode(hasText(date, substring = true) and hasClickAction()).performClick()
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { Themed(content = content) }
    }
}
