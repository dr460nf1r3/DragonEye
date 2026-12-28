package org.dr460nf1r3.dragoneye.feature.logs.editor

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_NOW
import org.dr460nf1r3.dragoneye.feature.logs.LOGS_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LabelSearchTest {
    private val source = SelectorSource()
    private val search = LabelSearch(source)
    private val place =
        LabelSearch
            .Place(LOGS_PROFILE, uid = "loki", range = TimeRange(start = LOGS_NOW.minusSeconds(1), end = LOGS_NOW))

    @Test
    fun `the other matchers narrow the list, but not a selector that Loki refuses`() =
        runTest {
            val node = LabelMatcher(name = "job", value = "node")
            val open = LabelMatcher(name = "job", value = ".*", operation = LabelMatcher.Operation.MATCHES)
            listOf(listOf(node), listOf(open), emptyList()).forEach { others ->
                search.ask(scope = this, place = place, label = null, others = others)
                runCurrent()
            }

            assertEquals(listOf("""{job="node"}""", null, null), source.selectors)
        }

    @Test
    fun `a name that the builder cannot read is not in the list`() =
        runTest {
            source.names = Outcome.Success(listOf("job", "json", "with space"))
            search.ask(scope = this, place = place, label = null, others = emptyList())
            runCurrent()

            assertEquals(listOf("job"), search.choices.value.entries)
        }

    @Test
    fun `an answer that comes too late does not replace the newer one`() =
        runTest {
            source.gate = CompletableDeferred()
            search.ask(scope = this, place = place, label = null, others = emptyList())
            runCurrent()
            assertNull("There is no answer yet", search.choices.value.entries)

            search.ask(scope = this, place = place, label = "job", others = emptyList())
            runCurrent()
            source.gate?.complete(Unit)
            runCurrent()

            assertEquals(LabelChoices("job", entries = listOf("node")), search.choices.value)
        }

    @Test
    fun `an error has an empty list, so the user can write the name`() =
        runTest {
            source.names = Outcome.Failure(StackError.Unreachable)
            search.ask(scope = this, place = place, label = null, others = emptyList())
            runCurrent()

            assertEquals(LabelChoices(entries = emptyList(), error = StackError.Unreachable), search.choices.value)
        }

    private class SelectorSource : LogSource by FakeLogSource() {
        val selectors = mutableListOf<String?>()
        var names: Outcome<List<String>> = Outcome.Success(listOf("job"))
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun labelNames(
            profile: Profile,
            source: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> {
            selectors += selector
            gate?.await()
            return names
        }

        override suspend fun labelValues(
            profile: Profile,
            source: String,
            label: String,
            range: TimeRange,
            selector: String?,
        ): Outcome<List<String>> = Outcome.Success(listOf("node"))
    }
}
