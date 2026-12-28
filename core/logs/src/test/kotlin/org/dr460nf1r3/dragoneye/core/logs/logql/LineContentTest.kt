package org.dr460nf1r3.dragoneye.core.logs.logql

import org.junit.Assert.assertEquals
import org.junit.Test

private const val SELECTOR = "{job=\"node\"}"

class LineContentTest {
    @Test
    fun `a stage that makes labels from the line gives its content away`() =
        assertContent(
            true,
            "| json",
            "| json msg=\"message\"",
            "| logfmt",
            "| logfmt --strict",
            "| logfmt msg=\"message\"",
            """| pattern "<ip> <_>"""",
            """| regexp "(?P<ip>\\S+)"""",
            "| unpack",
            "| label_format msg=`{{ __line__ }}`",
            "| line_format \"{{ .msg }}\" | logfmt",
            """|= "error" | drop pod | json | level="error"""",
        )

    @Test
    fun `a filter and a stage that only changes the line keep its content`() =
        assertContent(
            false,
            "",
            "|= \"| json\"",
            "!~ `debug|trace` |> \"<_> failed\"",
            "| level=\"error\"",
            "| line_format \"{{ .pod }}\"",
            "| decolorize",
            "| drop pod | keep job",
            "| unwrap duration(took)",
        )

    @Test
    fun `finds the stage in each part of a calculation`() {
        val all = "sum(rate($SELECTOR[5m]))"
        val parsed = "sum by (msg) (rate($SELECTOR | json [5m]))"

        assertEquals(false, hasLineContent("$all / $all"))
        assertEquals(true, hasLineContent("$all / $parsed"))
        assertEquals(false, hasLineContent(relabelled(all, label = "job")))
        assertEquals(true, hasLineContent(relabelled(parsed, label = "msg")))
    }

    @Test
    fun `a query for lines has their content`() {
        assertEquals(true, hasLineContent(SELECTOR))
        assertEquals(true, hasLineContent("$SELECTOR |= \"error\""))
    }

    /** Loki itself puts the period there, so each range of a normal dashboard has one. */
    @Test
    fun `a macro for the range hides no stage`() =
        listOf("\$__auto", "\$__interval", "\${__range}", "\${__range_s}s").forEach { range ->
            assertEquals(range, false, hasLineContent("sum(rate($SELECTOR[$range]))"))
            assertEquals(range, true, hasLineContent("sum(rate($SELECTOR | json [$range]))"))
        }

    @Test
    fun `a variable without a value can hide a stage`() =
        listOf(
            "rate($SELECTOR \$stages [5m])",
            "rate($SELECTOR | \$stages [5m])",
            "rate($SELECTOR[5m] \$stages)",
            "rate($SELECTOR[\$range | json])",
            "\$query",
        ).forEach { query -> assertEquals(query, true, hasLineContent(query)) }

    @Test
    fun `text that is not a query can have the content of a line`() =
        listOf("", "up", "sum(up)", "rate($SELECTOR[5m]", "rate($SELECTOR | new_parser [5m])").forEach { query ->
            assertEquals(query, true, hasLineContent(query))
        }

    private fun relabelled(
        query: String,
        label: String,
    ) = $$"""label_replace($$query, "to", "$1", "$$label", "(.*)")"""

    private fun assertContent(
        expected: Boolean,
        vararg stages: String,
    ) = stages.forEach { stage ->
        assertEquals(stage, expected, hasLineContent("sum by (msg) (count_over_time($SELECTOR $stage [5m]))"))
    }
}
