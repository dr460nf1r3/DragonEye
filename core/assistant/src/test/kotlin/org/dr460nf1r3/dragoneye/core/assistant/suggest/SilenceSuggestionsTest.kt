package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.assistant.AssistantBench
import org.dr460nf1r3.dragoneye.core.assistant.HOUR
import org.dr460nf1r3.dragoneye.core.assistant.NOW
import org.dr460nf1r3.dragoneye.core.assistant.alert
import org.dr460nf1r3.dragoneye.core.assistant.chat.StepState
import org.dr460nf1r3.dragoneye.core.assistant.failureOf
import org.dr460nf1r3.dragoneye.core.assistant.silence
import org.dr460nf1r3.dragoneye.core.assistant.tool.ToolName
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration

class SilenceSuggestionsTest {
    @Test
    fun `an acknowledgement has the labels that the alerts share and the time of the user`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += List(2) { alert("DiskFull", instance = "$it") } + alert("Slow")

            val input = """{"fingerprints": ["DiskFull-0", "DiskFull-1"], "reason": "The disk is ordered"}"""
            val suggestion = bench.suggest(ToolName.SUGGEST_ACKNOWLEDGEMENT, input)
            bench.confirm()

            val shared =
                listOf(
                    LabelMatcher(name = "alertname", value = "DiskFull"),
                    LabelMatcher(name = "severity", value = "critical"),
                )
            val comment = "ACK! The disk is ordered (suggested by the assistant of DragonEye)"
            assertEquals(
                SuggestedAction
                    .Acknowledge(alerts = listOf("DiskFull"), matchers = shared, minutes = 30, comment = comment),
                suggestion.action,
            )
            assertEquals(2, suggestion.alerts)
            val saved = bench.silences.saved.single()
            assertEquals(
                listOf(shared, NOW + Duration.ofMinutes(30), comment),
                saved.run { listOf(matchers, end, comment) },
            )
        }

    @Test
    fun `a group whose labels match an alert that is not in it is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += List(3) { alert("DiskFull", instance = "$it") }

            val input = """{"fingerprints": ["DiskFull-0", "DiskFull-1"], "reason": "r"}"""
            val failure = bench.failureOf(ToolName.SUGGEST_ACKNOWLEDGEMENT, input)

            assertTrue(failure, "DiskFull-2" in failure)
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `the acknowledgement of one alert leaves out an alert that has its labels and more`() =
        runTest {
            val bench = AssistantBench(this)
            val chosen = alert("DiskFull")
            val other = chosen.copy(fingerprint = Fingerprint("other"), labels = chosen.labels + ("disk" to "sda"))
            bench.alerts.alerts += listOf(chosen, other)

            val input = """{"fingerprints": ["DiskFull-a"], "reason": "r"}"""
            val suggestion = bench.suggest(ToolName.SUGGEST_ACKNOWLEDGEMENT, input)
            bench.confirm()

            assertEquals(1, suggestion.alerts)
            val saved = bench.silences.saved.single()
            assertTrue("$saved", LabelMatcher(name = "disk", value = "") in saved.matchers)
        }

    @Test
    fun `no acknowledgement without a firing alert or without a common label`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += alert("DiskFull")
            bench.alerts.alerts += alert("Slow").copy(labels = mapOf("alertname" to "Slow"))

            val gone = bench.failureOf(ToolName.SUGGEST_ACKNOWLEDGEMENT, """{"fingerprints": ["x"], "reason": "r"}""")
            val input = """{"fingerprints": ["DiskFull-a", "Slow-a"], "reason": "r"}"""
            val different = bench.failureOf(ToolName.SUGGEST_ACKNOWLEDGEMENT, input)

            assertEquals("No alert fires with x.", gone)
            assertTrue(different, "no label in common" in different)
        }

    @Test
    fun `a silence that the app or Alertmanager refuses is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)
            val problems =
                mapOf(
                    """"kind": "CREATE", "matchers": ["a=~\".*\""], "minutes": 5, "comment": "c"""" to "each alert",
                    """"kind": "CREATE", "matchers": [], "minutes": 5, "comment": "c"""" to "each alert",
                    """"kind": "CREATE", "matchers": ["a=~\"(\""], "minutes": 5, "comment": "c"""" to "is no matcher",
                    """"kind": "CREATE", "matchers": ["a=\"b\""], "minutes": 0, "comment": "c"""" to "minutes",
                    """"kind": "CREATE", "matchers": ["a=\"b\""], "comment": "c"""" to "needs minutes",
                    """"kind": "CREATE", "matchers": ["a=\"b\""], "minutes": 5, "comment": " """" to "needs a comment",
                    """"kind": "END", "id": "none"""" to "no active silence",
                )

            problems.forEach { (input, reason) ->
                val failure = bench.failureOf(ToolName.SUGGEST_SILENCE, "{$input}")
                assertTrue("$input: $failure", reason in failure)
            }
            assertEquals(emptyList<Any>(), bench.silences.saved)
        }

    @Test
    fun `an extension adds to the end of the silence and keeps the rest`() =
        runTest {
            val bench = AssistantBench(this)
            bench.silences.silences += silence()

            val action =
                bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "EXTEND", "id": "s1", "minutes": 30}""").action
            assertEquals(SuggestedAction.ExtendSilence(silence(), 30), action)
            bench.confirm()
            assertEquals(listOf(silence().toDraft().copy(end = NOW + Duration.ofMinutes(90))), bench.silences.saved)

            bench.undo()
            assertEquals(
                NOW + HOUR,
                bench.silences.silences
                    .single()
                    .end,
            )
        }

    @Test
    fun `a change keeps what the model did not name`() =
        runTest {
            val bench = AssistantBench(this)
            bench.silences.silences += silence()

            bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "CHANGE", "id": "s1", "matchers": ["job=\"node\""]}""")
            bench.confirm()

            val saved = bench.silences.saved.single()
            val comment = "New disk (suggested by the assistant of DragonEye)"
            assertEquals(
                silence()
                    .toDraft()
                    .copy(matchers = listOf(LabelMatcher(name = "job", value = "node")), comment = comment),
                saved,
            )
        }

    @Test
    fun `the end of a silence can be taken back`() =
        runTest {
            val bench = AssistantBench(this)
            bench.alerts.alerts += alert("DiskFull")
            bench.silences.silences += silence()

            assertEquals(1, bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "END", "id": "s1"}""").alerts)
            bench.confirm()
            assertEquals(listOf(SilenceState.EXPIRED), bench.silences.silences.map { it.state })

            bench.undo()
            val active = bench.silences.silences.single { it.state == SilenceState.ACTIVE }
            assertEquals(silence().matchers to silence().end, active.matchers to active.end)
        }

    @Test
    fun `the lists load again after each change that the server has or can have`() =
        runTest {
            val bench = AssistantBench(this)
            bench.silences.silences += silence()
            val changes = bench.silenceChanges.count
            bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "EXTEND", "id": "s1", "minutes": 30}""")

            bench.silences.error = StackError.Forbidden("Viewer")
            bench.confirm()
            assertEquals("a refused change", 0, changes.value)

            bench.silences.error = null
            bench.confirm()
            assertEquals("a saved change", 1, changes.value)

            bench.undo()
            assertEquals("its undo", 2, changes.value)

            bench.suggest(ToolName.SUGGEST_SILENCE, """{"kind": "END", "id": "s1"}""")
            bench.silences.areAnswersLost = true
            bench.confirm()
            assertEquals("an unknown end", 3, changes.value)
        }

    @Test
    fun `the step shows why there is no suggestion`() =
        runTest {
            val bench = AssistantBench(this)

            bench.failureOf(ToolName.SUGGEST_SILENCE, """{"kind": "EXTEND", "id": "s1"}""")

            assertEquals(
                StepState.Failed("EXTEND needs minutes."),
                bench.turn.steps
                    .single()
                    .state,
            )
        }
}
