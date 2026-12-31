package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

private val TEXT = Regex("""\b(?:Text|ActionChip|ChoiceChip|MenuChip)\(""")
private val PILL = Regex("""\bPillText\(""")
private val PAGE = Regex("""\bChoice(?:Page|Form|List)\(""")
private val PAGE_TEXT = Regex("""^(?:title|explanation) = """)
private val FACT = Regex("""\bFact\(""")
private val RESOURCE = Regex("""\bstringResource\(""")
private val SPACES = Regex("""\s+""")
private val REMEMBERED = Regex("""^remember\(\w+\) \{ (.*) \}$""")
private val NAME = Regex("""^\w+ = """)

/**
 * A line, a label or its value can have signs that nobody sees or that turn the text, and it can be too long for a
 * layout. An attacker can use this exactly where the user chooses a value.
 */
class LogTextTest {
    // QueryRuns makes the texts of a LogQL result visible before the console draws them.
    private val shared = productionFiles.filter { it.name in setOf("RunProblem", "QueryRow", "SuggestionList") }
    private val logFiles = filesIn(":feature:logs") + filesIn(":core:logview") + shared
    private val texts =
        logFiles.flatMap { file ->
            val shown =
                file.text.callsOf(TEXT).mapNotNull { call -> call.find { "text = " in it } ?: call.firstOrNull() }
            val formatted = file.text.callsOf(RESOURCE).flatMap { it.drop(1) }
            val facts = file.text.callsOf(FACT).flatMap { it.take(2) }
            val pills = file.text.callsOf(PILL).flatten()
            val headers = file.text.callsOf(PAGE).flatMap { it.filter(PAGE_TEXT::containsMatchIn) }
            (shown + pills + facts + formatted + headers).map { "${file.name}: ${it.replace(NAME, "")}" }
        }

    @Test
    fun `a text of the server is visible and has a limit`() {
        val raw = texts.filterNot { text -> text in OWN_TEXTS || text.isSafe() }

        assertEquals(
            "Use visibleName or visibleQuery of core:model, or give a reason in OWN_TEXTS",
            emptyList<String>(),
            raw,
        )
    }

    @Test
    fun `the shared files of both query languages still exist`() {
        assertEquals(
            listOf(":core:queryview", ":feature:query", ":feature:query"),
            shared.map { it.gradlePath }.sorted(),
        )
    }

    @Test
    fun `each reason is still necessary`() {
        assertEquals(emptySet<String>(), OWN_TEXTS.keys - texts.toSet())
    }

    // Another value next to the call, for example with a plus, is not safe.
    private fun String.isSafe(): Boolean {
        val call = substringAfter(": ").replace(REMEMBERED, "$1")
        val start = SAFE.find { call.startsWith(it) } ?: return false
        return call.argumentsAndEndFrom(start.length).second == call.lastIndex
    }

    private fun String.callsOf(function: Regex): List<List<String>> =
        function.findAll(this).map { argumentsAndEndFrom(it.range.last + 1).first }.toList()

    private fun String.argumentsAndEndFrom(start: Int): Pair<List<String>, Int> {
        val arguments = mutableListOf(StringBuilder())
        var depth = 0
        var end = start
        while (depth > 0 || this[end] != ')') {
            val sign = this[end++]
            if (sign in "({[") depth++
            if (sign in ")}]") depth--
            if (sign == ',' && depth == 0) arguments += StringBuilder() else arguments.last().append(sign)
        }
        return arguments.map { it.trim().replace(SPACES, " ") }.filter { it.isNotEmpty() } to end
    }

    private companion object {
        val SAFE = listOf("stringResource(", "visibleName(", "visibleQuery(")

        /** The text and the reason. */
        val OWN_TEXTS =
            mapOf(
                "BuilderEditor: shown" to "It uses visibleQuery.",
                "LiveStatus: text" to "It is a word of the app or the rate.",
                "LiveStatus: rateText(rate)" to "It is a number with words of the app.",
                "ChoiceList: row" to "It uses visibleName.",
                "ChoiceList: title" to "The step that calls it gives a safe text.",
                "ChoiceList: shown" to "It uses visibleName.",
                "ChoiceList: choices.error.message().explanation" to "The message of an error uses visibleStart.",
                "SettingsSheet: it" to "It is one of the limits.",
                "LogLineDetail: timeText(zone).moment(line.time, ChronoUnit.NANOS)" to "It is a time.",
                "LogLineDetail: text" to "It is a part of LineContent, which shows all of the visible text.",
                "LogLineRow: heading" to "It is the time and the word for the level.",
                "LogLineRow: remember(text, isWrapped) { shownText(text, isWrapped) }" to "It uses visibleStart.",
                "QueryRow: query.view()" to "It is a word for the language and the view.",
                "QueryRow: timeText(zone).moment(query.entry.ranAt)" to "It is a time.",
                "QueryRow: query.entry.name" to "The user wrote the name of the saved query.",
                "SuggestionList: error.message().title" to "It is a text of the app.",
                "SuggestionList: remember(entry) { entry.shownLabel() }" to "It uses visibleName or visibleQuery.",
                "SuggestionList: explanation" to "It uses visibleStart.",
                "SuggestionList: look.letter" to "It is the letter of a kind.",
                "SurroundingEnd: lines.endText(isNewer)" to "It is a text of the app with a number of days.",
                "ValueRow: shownName" to "It uses visibleName.",
            )
    }
}
