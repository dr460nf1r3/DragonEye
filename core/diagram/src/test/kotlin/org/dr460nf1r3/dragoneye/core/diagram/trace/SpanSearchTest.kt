package org.dr460nf1r3.dragoneye.core.diagram.trace

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from public/app/features/explore/TraceView/components/utils/filter-spans.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class SpanSearchTest {
    private val spans = listOf(sampleOf(first = 0, second = 1), sampleOf(first = 2, second = 1))

    @Test
    fun `finds a text in each part of a span`() {
        val only =
            listOf(
                "operationName0",
                "serviceName0",
                "kind0",
                "statusMessage0",
                "libraryVersion0",
                "traceState0",
                "tagKey0",
                "tagValue0",
                "logName0",
                "logFieldKey0",
                "logFieldValue0",
                "processTagKey0",
                "processTagValue0",
                "unset",
                "span-id-0",
            )

        assertEquals(only.associateWith { listOf(true, false) }, only.associateWith(::found))
        assertEquals(listOf(true, true), found("libraryName"))
        assertEquals(listOf(true, true), found("tagValue1"))
    }

    @Test
    fun `finds an ID only as a whole`() {
        assertEquals(listOf(false, false), found("span-id"))
    }

    @Test
    fun `finds any of several words without the case`() {
        assertEquals(listOf(true, true), found("KIND0 kind2"))
        assertEquals(listOf(false, true), found("  nothing   kind2 "))
    }

    private fun found(search: String) = spans.map { it.matches(search) }

    private fun sampleOf(
        first: Int,
        second: Int,
    ) = Span(
        id = "span-id-$first",
        operation = "operationName$first",
        service = "serviceName$first",
        start = 1.0,
        duration = 1.0,
        kind = "kind$first",
        statusCode = first,
        statusMessage = "statusMessage$first",
        library = "libraryName libraryVersion$first",
        state = "traceState$first",
        attributes = attributes(name = "tag", first = first, second = second),
        serviceAttributes = attributes(name = "processTag", first = first, second = second),
        events =
            listOf(
                SpanEvent(
                    name = "logName$first",
                    time = 1.0,
                    attributes = attributes(name = "logField", first = first, second = second),
                ),
            ),
    )

    private fun attributes(
        name: String,
        first: Int,
        second: Int,
    ) = listOf(first, second).map { Attribute(name = "${name}Key$it", value = "${name}Value$it") }
}
