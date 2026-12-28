package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

private val START_OF_TEXT_OR_VALUE = Regex("""\b(?:Text|RemovableChip)\(\s*(?:text = )?|\bstringResource\([^,()]+, """)

/**
 * A line, a label or its value can have signs that nobody sees or that turn the text, and it can be too long for a
 * layout. An attacker can use this exactly where the user chooses a value.
 */
class LogTextTest {
    private val texts =
        (filesIn(":feature:logs") + filesIn(":core:logview")).flatMap { file ->
            START_OF_TEXT_OR_VALUE.findAll(file.text).map { "${file.name}: ${file.text.argumentAt(it.range.last + 1)}" }
        }

    @Test
    fun `a text of the server is visible and has a limit`() {
        val raw = texts.filterNot { text -> text in OWN_TEXTS || SAFE.any { ": $it" in text } }

        assertEquals("Use visibleStart of core:model, or give a reason in OWN_TEXTS", emptyList<String>(), raw)
    }

    @Test
    fun `each reason is still necessary`() {
        assertEquals(emptySet<String>(), OWN_TEXTS.keys - texts.toSet())
    }

    private fun String.argumentAt(start: Int): String {
        var depth = 0
        return drop(start).takeWhile { sign ->
            if (sign == '(') depth++
            if (sign == ')') depth--
            depth >= 0 && (depth > 0 || sign !in ",\n")
        }
    }

    private companion object {
        val SAFE = listOf("stringResource(", "visibleStart(")

        /** The text and the reason. */
        val OWN_TEXTS =
            mapOf(
                "ChoiceList: choices.error.message().explanation" to "The message of an error uses visibleStart.",
                "SettingsSheet: it" to "It is one of the limits.",
                "LogLineDetail: timeText(zone).moment(line.time, ChronoUnit.NANOS)" to "It is a time.",
                "LogLineDetail: text" to "It is a part of LineContent, which shows all of the visible text.",
                "LogLineRow: heading" to "It is the time and the word for the level.",
                "LogLineRow: remember(text, isWrapped) { shownText(text, isWrapped) }" to "It uses visibleStart.",
                "ValueRow: shownName" to "It uses visibleStart.",
            )
    }
}
