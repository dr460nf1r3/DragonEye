package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.DISK_SILENCE
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.dashboard
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

private val RENEWED = SuggestionStatus.Open(isRenewed = true)
private const val STAR = """{"dashboard": "nodes", "isStarred": true}"""

/** One tap does only what the card says. */
class SuggestionCheckTest {
    /** Nobody chose the new alert, and the matchers of the acknowledgement could not leave it out. */
    @Test
    fun `an alert that starts after the suggestion is not silenced before the user saw the new number`() =
        runTest {
            val bench = AssistantBench(this)
            val chosen = alert("DiskFull")
            bench.alerts.alerts += chosen
            bench.suggest(ToolName.SUGGEST_ACKNOWLEDGEMENT, """{"fingerprints": ["DiskFull-a"], "reason": "r"}""")
            bench.alerts.alerts += chosen.copy(labels = chosen.labels + ("disk" to "sda"))

            bench.confirm()
            assertEquals(emptyList<Any>(), bench.silences.saved)
            assertEquals(RENEWED to 2, bench.suggestion.status to bench.suggestion.alerts)

            bench.confirm()
            assertEquals(1, bench.silences.saved.size)
        }

    @Test
    fun `a silence of fewer alerts than the card says needs no other tap`() =
        runTest {
            val bench = silenceOf(alerts = 2)
            bench.alerts.alerts.removeLast()

            bench.confirm()

            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
        }

    /** The question for many alerts already has the new number, so the card does not ask for it too. */
    @Test
    fun `more alerts than the limit give one question, which comes again only for a higher number`() =
        runTest {
            val bench = silenceOf(alerts = 1)
            bench.appLock.enabled.value = true
            bench.alerts.alerts += List(10) { alert("DiskFull", instance = "new $it") }

            bench.confirm()
            assertEquals(SuggestionStatus.NeedsConfirmation(alerts = 11), bench.suggestion.status)

            bench.alerts.alerts += alert("DiskFull", instance = "last")
            bench.confirmMany()
            assertEquals(SuggestionStatus.NeedsConfirmation(alerts = 12), bench.suggestion.status)
            assertEquals("The user saw another number", 0, bench.unlock.requests)
            assertEquals(emptyList<Any>(), bench.silences.saved)

            bench.confirmMany()
            assertTrue(bench.suggestion.status is SuggestionStatus.Done)
            assertEquals(1, bench.unlock.requests)
        }

    @Test
    fun `the check of an old suggestion never writes, also not at a double tap`() =
        runTest {
            val bench = star()
            bench.clock.pass(Duration.ofMinutes(15))

            bench.check()
            assertEquals(RENEWED, bench.suggestion.status)
            bench.check()

            assertEquals(RENEWED, bench.suggestion.status)
            assertFalse(bench.isStarred())
            bench.confirm()
            assertTrue(bench.isStarred())
        }

    /** The card has the button for the check again, because the app knows nothing new. */
    @Test
    fun `a suggestion stays old if its check fails`() =
        runTest {
            val bench = star()
            bench.clock.pass(Duration.ofMinutes(15))
            val checkedAt = bench.suggestion.checkedAt
            bench.catalog.error = StackError.Unreachable

            bench.check()

            assertEquals(SuggestionStatus.Open(error = StackError.Unreachable), bench.suggestion.status)
            assertEquals(checkedAt, bench.suggestion.checkedAt)
        }

    /** The old cards stay on the screen until the next chat is read, and its numbers start at 1 too. */
    @Test
    fun `a tap on a card of another chat has no effect`() =
        runTest {
            val bench = silenceOf(alerts = 1)
            val first = bench.chatId
            bench.run { startNew() }
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
            val id = SuggestionId(1)

            bench.run { suggestions.confirm(first, id) }
            bench.run { suggestions.dismiss(first, id) }
            assertEquals(SuggestionStatus.Open(), bench.suggestion.status)
            assertEquals(emptyList<Any>(), bench.silences.saved)

            bench.confirm()
            val done = bench.suggestion.status
            bench.run { suggestions.undo(first, id) }
            assertEquals(done, bench.suggestion.status)
        }

    private fun TestScope.silenceOf(alerts: Int) =
        AssistantBench(this).also { bench ->
            bench.alerts.alerts += List(alerts) { alert("DiskFull", instance = "$it") }
            bench.suggest(ToolName.SUGGEST_SILENCE, DISK_SILENCE)
        }

    private fun TestScope.star() =
        AssistantBench(this).also { bench ->
            bench.catalog.dashboards += dashboard()
            bench.suggest(ToolName.SUGGEST_STAR, STAR)
        }

    private fun AssistantBench.isStarred() = catalog.dashboards.single().isStarred
}
