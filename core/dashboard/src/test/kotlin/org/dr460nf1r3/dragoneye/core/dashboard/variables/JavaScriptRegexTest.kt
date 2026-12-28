package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The results in `javascript-regex.json` come from Node.js 22, for the patterns and texts in the same file. */
class JavaScriptRegexTest {
    @Test
    fun `finds what JavaScript finds`() {
        val cases = Json.decodeFromString<List<Case>>(resource("/javascript-regex.json"))

        assertTrue(cases.isNotEmpty())
        cases.forEach { case -> assertEquals("${case.pattern} in '${case.text}'", case.found, foundBy(case)) }
    }

    private fun foundBy(case: Case): List<Place>? {
        val regex = DashboardRegex.parse(case.pattern) ?: return null
        val all = regex.findAll(case.text)
        return (if (regex.isGlobal) all else all.take(1))
            .map { Place(at = it.range.first, groups = it.groups, named = it.named) }
            .toList()
    }

    private fun resource(name: String): String =
        checkNotNull(javaClass.getResourceAsStream(name)).use { it.readBytes().decodeToString() }

    @Serializable
    private data class Case(
        val name: String,
        val pattern: String,
        val text: String,
        val found: List<Place>?,
    )

    @Serializable
    private data class Place(
        val at: Int,
        val groups: List<String?>,
        val named: Map<String, String?> = emptyMap(),
    )
}
