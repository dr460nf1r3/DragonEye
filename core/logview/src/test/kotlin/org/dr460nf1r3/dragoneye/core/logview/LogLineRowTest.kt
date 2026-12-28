package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.logs.LogLevel
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration

private const val TIME = "12:00:05.007\u202fPM"

@RunWith(RobolectricTestRunner::class)
class LogLineRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a screen reader reads the time, the level and the line in one step`() {
        show(line("disk full", level = "err"))

        compose.onNodeWithText("disk full").assertTextEquals("$TIME · Error", "disk full")
    }

    @Test
    fun `each level has its own word`() {
        val resources = RuntimeEnvironment.getApplication().resources

        val words = LogLevel.entries.map { resources.getString(it.title) }

        assertEquals(listOf("Critical", "Error", "Warning", "Info", "Debug", "Trace"), words)
    }

    @Test
    @Config(qualifiers = "de-rDE")
    fun `the time and the level are in the language of the phone`() {
        show(line("disk full", level = "err"))

        compose.onNodeWithText("disk full").assertTextEquals("12:00:05,007 · Fehler", "disk full")
    }

    @Test
    fun `a line without a level only has its time`() {
        show(line("level=error"))

        compose.onNodeWithText("level=error").assertTextEquals(TIME, "level=error")
    }

    @Test
    fun `a line of another day has its date`() {
        show(line("old", time = NOON - Duration.ofDays(1)))

        compose.onNodeWithText("old").assertTextEquals("Sat, Dec 26, $TIME", "old")
    }

    @Test
    fun `a touch opens the line`() {
        var clicks = 0
        compose.setContent {
            Themed {
                LogLineRow(line = line("a\nb"), time = SHOWN_TIME, isWrapped = false, onClick = { clicks += 1 })
            }
        }

        compose
            .onNodeWithText("a b")
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `a panel can leave out the time and the level`() {
        val cases =
            listOf(
                Triple(SHOWN_TIME, true, "$TIME · Error"),
                Triple(null, true, "Error"),
                Triple(SHOWN_TIME, false, TIME),
                Triple(null, false, null),
            )
        compose.setContent {
            Themed {
                Column {
                    cases.forEachIndexed { index, (time, isLevelShown, _) ->
                        LogLineRow(
                            line = line("line $index", level = "error"),
                            time = time,
                            isWrapped = true,
                            onClick = {},
                            isLevelShown = isLevelShown,
                        )
                    }
                }
            }
        }

        cases.forEachIndexed { index, (_, _, heading) ->
            val texts = listOfNotNull(heading, "line $index")
            compose.onNodeWithText("line $index").assertTextEquals(*texts.toTypedArray())
        }
    }

    @Test
    fun `a line without an action is not a button`() {
        compose.setContent {
            Themed { LogLineRow(line = line("disk full"), time = SHOWN_TIME, isWrapped = false, onClick = null) }
        }

        compose.onNodeWithText("disk full").assertHasNoClickAction()
    }

    private fun show(line: LogLine) =
        compose.setContent { Themed { LogLineRow(line = line, time = SHOWN_TIME, isWrapped = true, onClick = {}) } }
}
