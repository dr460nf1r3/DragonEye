package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.problemOf
import org.dr460nf1r3.dragoneye.core.transform.shownAs
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs `renameByRegex` with a time and a value.
 * Ported from packages/grafana-data/src/transformations/transformers/renameByRegex.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class RenameByRegexTest {
    private val hosts = listOf(frameOf(times("Time", 3000), numbers("Value", 1).shownAs("web-01.example.com")))

    @Test
    fun `a new name can use the groups of the expression`() {
        assertEquals(listOf(null, "web-01"), shownAfter("([^.]+).example.com", pattern = "$1"))
    }

    @Test
    fun `replaces each place only with the global flag`() {
        assertEquals(listOf("TimE", "wEb-01.ExamplE.com"), shownAfter("/e/g", pattern = "E"))
        assertEquals(listOf("TimE", "wEb-01.example.com"), shownAfter("/e/", pattern = "E"))
    }

    @Test
    fun `a name that does not fit stays`() {
        assertEquals(listOf(null, "web-01.example.com"), shownAfter("([^.]+).bad-domain.com", pattern = "$1"))
        assertEquals(listOf(null, "web-01.example.com"), shownAfter("", pattern = ""))
    }

    @Test
    fun `without options, each name becomes fixed`() {
        assertEquals(listOf("Time", "web-01.example.com"), hosts.after("renameByRegex").shown())
    }

    @Test
    fun `the replacement has the signs of JavaScript`() {
        val cases =
            mapOf(
                "[$&]" to "[b]",
                "$$1" to "$1",
                "$1$2" to "b$2",
                "$10" to "b0",
                "$0" to "$0",
                "\$`-\$'" to "a-c",
                """\\""" to """\""",
            )

        cases.forEach { (pattern, expected) ->
            val shown =
                listOf(frameOf(numbers("abc", 1)))
                    .after("renameByRegex", options = options("/(b)/", pattern = pattern))
                    .shown()
            assertEquals(pattern, listOf("a${expected}c"), shown)
        }
        val named =
            listOf(frameOf(numbers("abc", 1)))
                .after("renameByRegex", options = options("/(?<mid>b)/", pattern = "<$<mid>$<no>>"))
        assertEquals(listOf("a<b>c"), named.shown())
    }

    @Test
    fun `an expression with an error is a problem`() {
        assertEquals(
            "'/[/' is not a valid regular expression.",
            hosts.problemOf("renameByRegex", options = options("/[/", pattern = "$1")),
        )
    }

    private fun shownAfter(
        regex: String,
        pattern: String,
    ) = hosts.after("renameByRegex", options = options(regex, pattern = pattern)).shown()

    private fun options(
        regex: String,
        pattern: String,
    ) = """{"regex": "$regex", "renamePattern": "$pattern"}"""

    private fun List<Frame>.shown() = single().fields.map { it.options.displayName }
}
