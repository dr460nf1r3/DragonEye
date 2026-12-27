package org.dr460nf1r3.dragoneye.core.query.log

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery.Mode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class QueryLogTest {
    private val up = ConsoleQuery("up")
    private val down = ConsoleQuery("down")

    @Test
    fun `a query that runs again moves to the top`() {
        val log = QueryLog().withRun(up, second(1)).withRun(down, second(2)).withRun(ConsoleQuery(" up\n"), second(3))

        assertEquals(listOf("up" to second(3), "down" to second(2)), log.past.map { it.expression to it.ranAt })
    }

    @Test
    fun `a table and a graph of an expression are two entries`() {
        val log = QueryLog().withRun(up, second(1)).withRun(up.copy(mode = Mode.GRAPH), second(2))

        assertEquals(listOf(Mode.GRAPH, Mode.TABLE), log.past.map { it.mode })
    }

    @Test
    fun `an empty query is not in the history`() {
        assertEquals(QueryLog(), QueryLog().withRun(ConsoleQuery("  "), second(1)))
    }

    @Test
    fun `keeps the last hundred queries`() {
        val log = (1..101).fold(QueryLog()) { log, number -> log.withRun(ConsoleQuery("q$number"), second(number)) }

        assertEquals(100, log.past.size)
        assertEquals("q101" to "q2", log.past.first().expression to log.past.last().expression)
    }

    @Test
    fun `saved queries have one name each and the order of the names`() {
        val log =
            QueryLog()
                .withSaved("b", up)
                .withSaved("A", up)
                .withSaved(" b ", ConsoleQuery("changed", Mode.GRAPH))

        assertEquals(listOf("A" to "up", "b" to "changed"), log.saved.map { it.name to it.expression })
        assertEquals(Mode.GRAPH, log.saved.last().mode)
    }

    @Test
    fun `does not save a query without a name or an expression`() {
        assertEquals(QueryLog(), QueryLog().withSaved(" ", up).withSaved("a", ConsoleQuery(" ")))
    }

    @Test
    fun `removes entries`() {
        val log =
            QueryLog()
                .withRun(up, second(1))
                .withRun(down, second(2))
                .withSaved("a", up)
                .withSaved("b", up)

        assertEquals(listOf("up"), log.withoutPast(log.past.first()).past.map { it.expression })
        assertEquals(log.saved to emptyList<QueryLog.Past>(), log.withoutHistory().let { it.saved to it.past })
        assertEquals(listOf("b"), log.withoutSaved("a").saved.map { it.name })
    }

    /** The app reads the file of an older version after an update. */
    @Test
    fun `the format of the file does not change`() {
        val text =
            """{"past":[{"expression":"up","mode":"TABLE","ranAt":"1970-01-01T00:00:01Z"}],""" +
                """"saved":[{"name":"a","expression":"up","mode":"GRAPH"}]}"""
        val log = QueryLog().withRun(up, second(1)).withSaved("a", up.copy(mode = Mode.GRAPH))

        assertEquals(text, Json.encodeToString(log))
        assertEquals(log, Json.decodeFromString<QueryLog>(text))
    }

    private fun second(number: Int): Instant = Instant.ofEpochSecond(number.toLong())
}
