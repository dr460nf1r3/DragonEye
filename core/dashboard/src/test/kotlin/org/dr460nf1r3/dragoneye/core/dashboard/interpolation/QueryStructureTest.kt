package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.dr460nf1r3.dragoneye.core.dashboard.chosen
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.variables.MULTI
import org.dr460nf1r3.dragoneye.core.dashboard.variables.customVariable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private val STRING_WITH_ESCAPES = listOf(""""(\\[\s\S]|[^"\\])*"""", """'(\\[\s\S]|[^'\\])*'""")
private val FILTERS = Variable.Filters(name = "v", label = null, isHidden = false, saved = null, sourceUid = "prom")
private val WORDS = listOf("""[A-Za-z0-9_:]+(\.[0-9]+)?""", """[ \n\r\t]+""", """[\s\S]""")

/** The reader does not use the code of the app. It has a letter for each token, and the other signs as they are. */
class QueryStructureTest {
    private val raw = listOf("`[^`]*`")

    // The scanner of Loki 3.7.11 has the mode `GoTokens`, which skips the comments of Go.
    private val logqlComments = listOf("(#|//)[^\n]*", """/\*[\s\S]*?\*/""")

    // `isEndOfLine` in `promql/parser/lex.go` of Prometheus 3.16.0 also has the carriage return.
    private val promqlComment = listOf("#[^\r\n]*")
    private val sqlStrings =
        listOf("""'(\\[\s\S]|''|[^'\\])*'""", """"(\\[\s\S]|""|[^"\\])*"""", "`(``|[^`])*`")
    private val sqlComments = listOf("""--[ \t\r][^\n]*""", """--(?=\n)""", "(#|//)[^\n]*", """/\*[\s\S]*?\*/""")

    @Test
    fun `no value changes the structure of a PromQL query`() =
        assertStructure(
            language = QueryLanguage.PROMQL,
            tokens = STRING_WITH_ESCAPES + raw + promqlComment,
            queries =
                listOf(
                    "rate(@[5m]) + topk(@, up) # @ `\" '\n + @",
                    "up # @ '\r + @ + up{a=\"@\"} # @",
                    """up{a="@", b='@', c=~`x@`, d="\\@", e='"@'} offset @""",
                    """a["@"]@{x="\"@"}""",
                ),
        )

    @Test
    fun `no value changes the structure of a LogQL query`() =
        assertStructure(
            language = QueryLanguage.LOGQL,
            tokens = STRING_WITH_ESCAPES + raw + logqlComments,
            queries =
                listOf(
                    """{a="@", b=~`@`} |= `@` | json | b="@" @ # @""" + "\n| @",
                    "sum by (@) (rate({a='@'}[@]))",
                    """{a="@"} // @ '""" + "\n| b=@",
                    """{a="@"} /* @ ' */ | b=@ | c="@"""",
                    """rate({a="@"}[5m]) /*/ ' */ > @ /* a *// @""",
                ),
        )

    @Test
    fun `no value changes the structure of an SQL expression`() =
        assertStructure(
            language = QueryLanguage.SQL,
            tokens = sqlStrings + sqlComments,
            queries =
                listOf(
                    "SELECT 1 FROM A /* @ */",
                    "SELECT 1 /*/ ' */ FROM A WHERE a = @",
                    "SELECT 1 /* ' *// @ FROM A WHERE a = '@'",
                    "SELECT 1 FROM A -- @\nLIMIT 1",
                    "SELECT '@', \"@\", `@` FROM A",
                    """SELECT @, `@` FROM A WHERE b = '@' AND c = "@" /* @ ' */ AND d = @""",
                    """
                    SELECT 'it''s @', '\'@' -- @ '
                    FROM A # @ '
                    LIMIT @ // @ '
                    """.trimIndent(),
                ),
        )

    @Test
    fun `no value changes the structure of a formula`() =
        assertStructure(QueryLanguage.MATH, tokens = STRING_WITH_ESCAPES, queries = listOf($$"$A * @ + abs(@)"))

    private fun assertStructure(
        language: QueryLanguage,
        tokens: List<String>,
        queries: List<String>,
    ) {
        val reader = Regex((tokens + WORDS).joinToString("|"))
        val random = Random(7)
        var sent = 0
        repeat(6_000) {
            val value = List(random.nextInt(from = 1, until = 7)) { PIECES.random(random) }.joinToString("")
            val query = queries.random(random).replace(oldValue = "@", newValue = referenceTo(random))
            val kind = KINDS.random(random)
            val result = kind(value).query(query, language)
            if (result is Outcome.Success) {
                sent += 1
                val harmless = kind("x").query(query, language) as Outcome.Success
                assertEquals("$query <- $value", structure(harmless.value, reader), structure(result.value, reader))
            } else {
                assertEquals(Outcome.Failure(StackError.ValueRefused(setOf("v"))), result)
            }
        }
        assertTrue("$language: only $sent queries", sent > 100)
    }

    private fun referenceTo(random: Random): String =
        REFERENCES.random(random).let { if (it.isEmpty()) $$"$v" else $$"${v:$$it}" }

    private fun structure(
        query: String,
        reader: Regex,
    ): String =
        reader.replace(query) { token ->
            val text = token.value
            when {
                text.length > 1 && text.first() in "\"'`" -> "S"
                text.length > 1 && text.first() in "#-/" -> "C"
                text.first().isLetterOrDigit() || text.first() == '_' -> "W"
                else -> text
            }
        }

    private companion object {
        val KINDS = listOf(::textbox, ::list, ::filters, ::groups)

        val PIECES =
            listOf("\"", "'", "`", "\\", "\n", "\r", "a", "5m", " ", "or", ")", "(", "{", "}", "[", "]", ",", "|") +
                listOf("#", "--", "/*", "*/", ";", ".", "-", "=", "\$v", "\u0000", "\u2028", "''", "\\'", "+", "1")
        val REFERENCES =
            listOf("", "raw", "csv", "pipe", "regex", "text", "json", "glob", "lucene", "sqlstring", "distributed") +
                listOf("percentencode", "queryparam", "html", "unknown", "singlequote", "doublequote")
    }
}

private fun textbox(value: String): Interpolation =
    using(Variable.Textbox(name = "v", label = null, isHidden = false, saved = null), chosen(value))

private fun list(value: String): Interpolation = using(customVariable("v", emptyList(), MULTI), chosen(value))

// The data source writes the expression, with the value as a string of its language.
private fun filters(value: String): Interpolation =
    using(
        FILTERS,
        VariableValue.Filtered(listOf(LabelFilter("job", LabelFilter.Operator.EQUAL, listOf(value)))),
        expression = "job=\"${StringForm.QUOTED.escape(value)}\"",
    )

private fun groups(value: String): Interpolation =
    using(FILTERS, VariableValue.Filtered(emptyList(), groups = listOf(value)))

private fun using(
    variable: Variable,
    value: VariableValue,
    expression: String = "",
): Interpolation {
    val resolved = ResolvedVariable(variable, emptyList(), value).copy(expression = expression, isFree = true)
    return Interpolation(listOf(resolved), Globals(emptyMap()))
}
