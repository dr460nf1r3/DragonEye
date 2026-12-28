package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.labeled
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `order` with names, labels and places.
 * Ported from packages/grafana-data/src/transformations/transformers/order.test.ts of Grafana 13.4.0 (Apache-2.0).
 */
class OrderFieldsTest {
    private val weather =
        listOf(frameOf(times("time", 3000), numbers("temperature", 10.3), numbers("humidity", 80)))

    @Test
    fun `puts the fields at their places`() {
        val options = """{"orderByMode": "manual", "indexByName": {"time": 2, "temperature": 0, "humidity": 1}}"""

        assertEquals(listOf("temperature", "humidity", "time"), weather.namesAfter(options))
    }

    @Test
    fun `a field without a place comes last`() {
        val options = """{"orderByMode": "manual", "indexByName": {"time": 2, "pressure": 0, "humidity": 1}}"""

        assertEquals(listOf("humidity", "time", "temperature"), weather.namesAfter(options))
    }

    @Test
    fun `without places, the order stays as it is`() {
        assertEquals(listOf("time", "temperature", "humidity"), weather.namesAfter("""{"indexByName": {}}"""))
        assertEquals(listOf("time", "temperature", "humidity"), weather.namesAfter("{}"))
    }

    @Test
    fun `orders by labels and names in the given directions`() {
        val cases =
            mapOf(
                "" to "123",
                "user+" to "213",
                "name+" to "123",
                "user-" to "132",
                "name-" to "321",
                "user- name-" to "312",
                "user+ name+" to "213",
                "user+ name-" to "231",
                "user- name+" to "132",
                "pod+" to "123",
                "pod+ name+" to "123",
                "pod+ name-" to "213",
                "pod+ user+" to "213",
                "pod+ user-" to "123",
                "pod+ user- name-" to "123",
                "pod+ user+ name+" to "213",
                "pod+ user+ name-" to "213",
                "pod+ user- name+" to "123",
                "pod- user+" to "321",
                "pod- name+" to "312",
                "pod- name-" to "321",
                "pod- user+ name+" to "321",
                "pod- user+ name-" to "321",
                "pod- user- name+" to "312",
                "pod- user-" to "312",
                "pod- user- name-" to "312",
                "pod-" to "312",
                "pod- name- user-" to "321",
                "user- pod- name-" to "312",
                "user- name- pod-" to "312",
                "name- pod- user-" to "321",
                "name- user- pod-" to "321",
            )

        cases.forEach { (order, expected) ->
            val options = """{"orderByMode": "auto", "orderBy": [${order.asItems()}]}"""
            assertEquals(order, expected.map { "Series-$it" }, SERIES.namesAfter(options))
        }
    }

    @Test
    fun `the first time field stays first`() {
        val options = """{"orderByMode": "auto", "orderBy": [{"type": "name", "desc": false}]}"""

        assertEquals(listOf("time", "humidity", "temperature"), weather.namesAfter(options))
    }

    private fun List<Frame>.namesAfter(options: String) = after("order", options).single().fields.map { it.name }

    private fun String.asItems() =
        split(" ").filter { it.isNotEmpty() }.joinToString { item ->
            val name = item.dropLast(1)
            val type = if (name == "name") """"type": "name"""" else """"type": "label", "name": "$name""""
            """{$type, "desc": ${item.endsWith("-")}}"""
        }

    private companion object {
        val SERIES =
            listOf(
                frameOf(
                    numbers("Series-1", 10.3).labeled("pod" to "123", "user" to "555"),
                    numbers("Series-2", 100.3).labeled("pod" to "123", "user" to "312"),
                    numbers("Series-3", 10_000.3).labeled("pod" to "456", "user" to "555"),
                ),
            )
    }
}
