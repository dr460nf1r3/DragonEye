package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `filterFieldsByName` with one table.
 * Ported from packages/grafana-data/src/transformations/transformers/filterByName.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class FilterFieldsByNameTest {
    private val frame =
        frameOf(times("startsWithA", 1000), flags("B", listOf(true)), texts("startsWithC", "a"), numbers("D", 1))

    @Test
    fun `includes and excludes fields by patterns and names`() {
        val pattern = """"pattern": "/^(startsWith)/""""
        val names = """"names": ["startsWithA", "startsWithC"]"""
        val cases =
            mapOf(
                "{}" to listOf("startsWithA", "B", "startsWithC", "D"),
                """{"include": {$pattern}}""" to listOf("startsWithA", "startsWithC"),
                """{"exclude": {$pattern}}""" to listOf("B", "D"),
                """{"exclude": {$pattern}, "include": {"pattern": "/^(B)$/"}}""" to listOf("B"),
                """{"include": {$names}}""" to listOf("startsWithA", "startsWithC"),
                """{"include": {"names": []}}""" to listOf("startsWithA", "B", "startsWithC", "D"),
                """{"exclude": {$names}}""" to listOf("B", "D"),
                """{"exclude": {$names}, "include": {"names": ["B"]}}""" to listOf("B"),
                """{"include": {$pattern, "names": ["B"]}}""" to listOf("startsWithA", "B", "startsWithC"),
                """{"exclude": {$pattern, "names": ["startsWithA"]}}""" to listOf("B", "D"),
                """{"exclude": {$names}, "include": {"pattern": "/^(B)$/"}}""" to listOf("B"),
            )

        cases.forEach { (options, expected) ->
            assertEquals(options, listOf(expected), listOf(frame).namesAfter(options))
        }
    }

    @Test
    fun `a frame can keep only its time`() {
        val frames = listOf("A", "B").map { frameOf(times("Time", 1000), numbers("Value $it", 1), refId = it) }
        val expected = listOf(listOf("Time"), listOf("Time", "Value B"))

        assertEquals(expected, frames.namesAfter("""{"include": {"names": ["Time", "Value B"]}}"""))
        assertEquals(expected, frames.namesAfter("""{"exclude": {"names": ["Value A"]}}"""))
    }

    @Test
    fun `the names can come from a variable`() {
        listOf("B,D", "{B,D}").forEach { variable ->
            val include = """"include": {"names": ["startsWithA"], "variable": "$variable"}"""

            assertEquals(listOf(listOf("B", "D")), listOf(frame).namesAfter("""{"byVariable": true, $include}"""))
            assertEquals(listOf(listOf("startsWithA")), listOf(frame).namesAfter("{$include}"))
        }
    }

    private fun List<Frame>.namesAfter(options: String) =
        after("filterFieldsByName", options).map { frame -> frame.fields.map { it.name } }
}
