package org.dr460nf1r3.dragoneye.core.dashboard.variables

import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable.Sort.Order
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.dashboard.regex.StepBudget
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from public/app/features/variables/query/reducer.test.ts of Grafana 13.4.0 (AGPL-3.0-only). */
class VariableOptionsTest {
    private val namedGroups = """/somevalue="(?<value>[^"]+)|somelabel="(?<text>[^"]+)/gi"""

    @Test
    fun `takes the group of a match`() {
        assertEquals(listOf("A" to "A"), optionsOf(regex = "/.*(a).*/i", value = "A"))
        assertEquals(emptyList<Any>(), optionsOf(regex = "/.*(a).*/i", value = "B"))
        val metric = """instance_counter{someother="atext",something="avalue"}"""
        assertEquals(listOf("counter" to "counter"), optionsOf(regex = """/.*_(\w+)\{/gi""", value = metric))
    }

    @Test
    fun `takes the named groups in their order`() {
        val regex = """/somelabel="(?<text>[^"]+).*somevalue="(?<value>[^"]+)/i"""

        assertEquals(
            listOf("atext" to "avalue"),
            optionsOf(regex = regex, value = """A{somelabel="atext",somevalue="avalue"}"""),
        )
    }

    @Test
    fun `a text that only looks like a named group is not one`() {
        assertEquals(listOf("<text>a" to "<text>a"), optionsOf(regex = """/\(?<text>a/""", value = "<text>a"))
    }

    @Test
    fun `takes the named groups of different matches`() {
        val expected =
            mapOf(
                """A{somelabel="atext",somevalue="avalue"}""" to listOf("atext" to "avalue"),
                """A{somename="atext",somevalue="avalue"}""" to listOf("avalue" to "avalue"),
                """A{somelabel="atext",somename="avalue"}""" to listOf("atext" to "atext"),
                """A{someother="atext",something="avalue"}""" to emptyList(),
            )

        assertEquals(expected, expected.mapValues { (metric, _) -> optionsOf(regex = namedGroups, value = metric) })
    }

    @Test
    fun `an empty match ends a global expression`() {
        assertEquals(listOf("" to ""), optionsOf(regex = "/(\\d*)/g", value = "web12"))
    }

    @Test
    fun `sorts numbers in texts as people do`() {
        val expected =
            mapOf(
                listOf("12-lax01", "4-sjc01", "21-lhr01") to listOf("4-sjc01", "12-lax01", "21-lhr01"),
                listOf("lax01", "sjc01", "sjc02", "lhr01") to listOf("lax01", "lhr01", "sjc01", "sjc02"),
                listOf("4m10", "4m2", "4m1", "4m4") to listOf("4m1", "4m2", "4m4", "4m10"),
                listOf("\u0663", "\u0661\u0660", "9") to listOf("9", "\u0661\u0660", "\u0663"),
            )

        val natural = Sort(Order.NATURAL, isDescending = false)
        val actual = expected.mapValues { (texts, _) -> texts.map(::optionOf).inOrder(natural).map { it.text } }
        assertEquals(expected, actual)
    }

    private fun optionsOf(
        regex: String,
        value: String,
    ): List<Pair<String, String>> =
        OptionFilter
            .parse(regex, StepBudget())
            ?.optionsIn(listOf(optionOf(value)), isText = false)
            .orEmpty()
            .map { option: VariableOption -> option.text to option.value }
}
