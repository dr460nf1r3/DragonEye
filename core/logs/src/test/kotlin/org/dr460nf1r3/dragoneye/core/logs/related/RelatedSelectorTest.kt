package org.dr460nf1r3.dragoneye.core.logs.related

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

private val START = Instant.parse("2026-12-27T14:00:00Z")

class RelatedSelectorTest {
    private val source = FakeLogSource()

    @Test
    fun `an alert gives its labels, but not its own name, its severity and empty values`() {
        val labels =
            mapOf("alertname" to "DiskFull", "severity" to "critical", "job" to "node", "host" to "web-1", "team" to "")

        assertEquals(listOf("job" isValue "node", "host" isValue "web-1"), alertWith(labels).logMatchers())
    }

    /** The cause is often before the start, because a rule can wait before it fires. */
    @Test
    fun `an alert gives the hour before its start and the quarter of an hour after it`() {
        val period = alertWith(emptyMap()).logPeriod

        assertEquals(TimeRange(start = START - Duration.ofHours(1), end = START + Duration.ofMinutes(15)), period)
    }

    @Test
    fun `the selector has only the labels that Loki has`() =
        runTest {
            store("job" to "node", "host" to "web-1")

            val matchers = listOf("job" isValue "node", "mode" isValue "idle", "host" isValue "web-1")
            assertEquals("""{job="node", host="web-1"}""", find(matchers))
        }

    @Test
    fun `the selector keeps each operation and escapes the value`() =
        runTest {
            store("job" to "node", "path" to "C:\\")

            val matchers =
                listOf(
                    LabelMatcher(name = "job", value = "node|app", Operation.MATCHES),
                    LabelMatcher(name = "path", value = "C:\\", Operation.EQUALS),
                )
            assertEquals("""{job=~"node|app", path="C:\\"}""", find(matchers))
        }

    @Test
    fun `no selector exists without a common label`() =
        runTest {
            store("app" to "node")

            assertNull(find(listOf("job" isValue "node")))
            assertNull(find(emptyList()))
        }

    /** Loki refuses such a selector, because it accepts each stream. */
    @Test
    fun `no selector exists if each matcher also accepts a stream without the label`() =
        runTest {
            store("job" to "node", "mode" to "idle")

            val broad =
                listOf(
                    LabelMatcher(name = "job", value = ".*", Operation.MATCHES),
                    LabelMatcher(name = "mode", value = "idle", Operation.NOT_EQUALS),
                )
            assertNull(find(broad))
        }

    @Test
    fun `a wrong regular expression is left out`() =
        runTest {
            store("job" to "node", "mode" to "idle")

            val matchers = listOf("job" isValue "node", LabelMatcher(name = "mode", value = "(", Operation.MATCHES))
            assertEquals("""{job="node"}""", find(matchers))
        }

    @Test
    fun `a label with the name of a parser is left out, because no selector can have it`() =
        runTest {
            store("job" to "node", "json" to "yes")

            assertEquals("""{job="node"}""", find(listOf("json" isValue "yes", "job" isValue "node")))
        }

    @Test
    fun `only the labels of the period count`() =
        runTest {
            store("job" to "node", at = START - Duration.ofDays(2))

            assertNull(find(listOf("job" isValue "node")))
        }

    @Test
    fun `an error of Loki is not a missing label`() =
        runTest {
            source.failure = StackError.Unreachable

            assertEquals(Outcome.Failure(StackError.Unreachable), ask(listOf("job" isValue "node")))
        }

    private suspend fun find(matchers: List<LabelMatcher>): String? = ask(matchers).expectSuccess()

    private suspend fun ask(matchers: List<LabelMatcher>): Outcome<String?> =
        source.selectorFor(
            matchers = matchers,
            profile = SAMPLE_PROFILE,
            source = "loki",
            range = TimeRange(start = START - Duration.ofHours(1), end = START),
        )

    private fun store(
        vararg labels: Pair<String, String>,
        at: Instant = START - Duration.ofMinutes(5),
    ) {
        source.stored += LogLine(time = at, text = "a line", stream = LogStream(labels.toMap()))
    }

    private infix fun String.isValue(value: String) = LabelMatcher(name = this, value = value)

    private fun alertWith(labels: Map<String, String>) =
        Alert(
            fingerprint = Fingerprint("a1"),
            labels = labels,
            annotations = emptyMap(),
            state = AlertState.ACTIVE,
            receivers = emptyList(),
            startedAt = START,
            silencedBy = emptyList(),
            generatorUrl = null,
        )
}
