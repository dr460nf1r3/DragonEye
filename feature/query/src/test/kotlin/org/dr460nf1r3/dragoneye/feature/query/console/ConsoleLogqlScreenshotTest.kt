package org.dr460nf1r3.dragoneye.feature.query.console

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.core.query.completion.Completion.Kind
import org.dr460nf1r3.dragoneye.core.query.completion.CompletionList
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.sin

private const val ERRORS = $$"""sum by (job) (count_over_time({job=~".+"} |= "error" [$__auto]))"""
private const val UNFINISHED = """sum by (job) (rate({job="nginx"} ))"""
private val JOBS =
    Frame(
        refId = "A",
        name = null,
        fields =
            listOf(
                field("Value", Column.Numbers(listOf(412.0, 96.0, 3.0))),
                field("job", Column.Texts(listOf("nginx", "api", "grafana"))),
                field("Time", Column.Times(List(3) { CONSOLE_NOW.toEpochMilli() })),
            ),
    )
private val STAGES =
    listOf(
        Completion(
            kind = Kind.DURATION,
            label = "[\$__auto]",
            insertion = "[\$__auto]",
            documentation = "The step of a graph, and the whole period of a table",
        ),
        Completion(
            kind = Kind.KEYWORD,
            label = "|=",
            insertion = "|= \"\"",
            documentation = "The line contains the text",
        ),
        Completion(
            kind = Kind.KEYWORD,
            label = "| json",
            insertion = "| json",
            documentation = "Makes a label from each JSON field",
        ),
        Completion(
            kind = Kind.KEYWORD,
            label = "| unwrap",
            insertion = "| unwrap",
            documentation = "Calculates with the number in a label",
        ),
    )

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ConsoleLogqlScreenshotTest {
    private val table = logql(ERRORS)
    private val graph = table.copy(mode = ConsoleQuery.Mode.GRAPH)
    private val lines = logql("""{job="nginx"} |= "error"""")
    private val shownGraph =
        open(
            graph,
            ConsoleResult(
                answer(
                    graph,
                    series("nginx") { 40 + 20 * sin(it / 6.0) },
                    series("api") { 12 + 6 * sin(it / 9.0) },
                ),
            ),
        )
    private val shownTable = open(table, ConsoleResult(answer(table, JOBS)))
    private val refused = open(lines, ConsoleResult(refused = lines))
    private val noSource = open(table).copy(hasSource = false)
    private val completion =
        open(logql(UNFINISHED)).copy(
            suggestions = Suggestions(CompletionList(start = 33, end = 33, entries = STAGES), isManual = false),
        )

    @Test
    fun graph() = screen("Logql_graph", shownGraph)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun graphDark() = screen("Logql_graph_dark", shownGraph)

    @Test
    @Config(fontScale = 2f)
    fun graphLargeFont() = screen("Logql_graph_large_font", shownGraph)

    @Test
    @Config(qualifiers = WIDE)
    fun graphWide() = screen("Logql_graph_wide", shownGraph)

    @Test
    fun table() = screen("Logql_table", shownTable)

    @Test
    fun completion() = screen("Logql_completion", completion, cursor = 33)

    @Test
    fun lines() = screen("Logql_lines", refused)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun linesDark() = screen("Logql_lines_dark", refused)

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun linesGermanLargeFont() = screen("Logql_lines_german_large_font", refused)

    @Test
    fun noSource() = screen("Logql_no_source", noSource)

    @Test
    @Config(qualifiers = WIDE)
    fun noSourceWide() = screen("Logql_no_source_wide", noSource)

    @Test
    fun unknownMacro() {
        val query = logql($$"""rate({job="nginx"}[$__rate_interval])""")
        screen("Logql_unknown_macro", open(query, ConsoleResult(answer(ConsoleQuery("up"), CONSOLE_TABLE))))
    }

    private fun logql(expression: String) = ConsoleQuery(expression, language = QueryLanguage.LOGQL)
}
