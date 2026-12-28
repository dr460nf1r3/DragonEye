package org.dr460nf1r3.dragoneye.core.alerts

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher.Operation
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.junit.Assert.assertEquals
import org.junit.Test

/** The relay and the app have separate updates. If one of these texts changes, an older one does not understand it. */
class HistoryFormatTest {
    @Test
    fun `the query keeps its format`() {
        val query =
            HistoryQuery(
                range = TimeRange(start = NOW.minusSeconds(60), end = NOW),
                matchers = Operation.entries.map { LabelMatcher(name = "job", value = "a", operation = it) },
                fingerprint = Fingerprint("abc"),
                before = 7,
                limit = 20,
            )
        val matchers =
            listOf(""""operation":"!="""", """"operation":"=~"""", """"operation":"!~"""")
                .joinToString(",") { """{"name":"job","value":"a",$it}""" }
        val text =
            """{"range":{"start":"2026-12-27T05:59:00Z","end":"2026-12-27T06:00:00Z"},""" +
                """"matchers":[{"name":"job","value":"a"},$matchers],""" +
                """"fingerprint":"abc","before":7,"limit":20}"""

        assertEquals(text, Json.encodeToString(query))
        assertEquals(query, Json.decodeFromString<HistoryQuery>(text))
    }

    @Test
    fun `the page keeps its format`() {
        val occurrence =
            AlertOccurrence(
                id = 7,
                fingerprint = Fingerprint("abc"),
                labels = mapOf("job" to "a"),
                annotations = mapOf("summary" to "b"),
                startedAt = NOW,
                resolvedAt = null,
                notifiedAt = NOW,
                generatorUrl = null,
            )
        val text =
            """{"occurrences":[{"id":7,"fingerprint":"abc","labels":{"job":"a"},"annotations":{"summary":"b"},""" +
                """"startedAt":"2026-12-27T06:00:00Z","resolvedAt":null,"notifiedAt":"2026-12-27T06:00:00Z",""" +
                """"generatorUrl":null}],"next":7}"""

        assertEquals(text, Json.encodeToString(HistoryPage(listOf(occurrence), next = 7)))
        assertEquals(HistoryPage(listOf(occurrence), next = 7), Json.decodeFromString<HistoryPage>(text))
    }
}
