package org.dr460nf1r3.dragoneye.core.dashboard.variables

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The names in the file are for people.
private val JSON = Json { ignoreUnknownKeys = true }

/**
 * The results come from Node.js. The script `src/test/node/javascript-regex.js` writes them. Its random patterns have a
 * fixed seed.
 */
class JavaScriptRegexTest {
    @Test
    fun `finds what JavaScript finds`() {
        val cases = JSON.decodeFromString<List<Case>>(resource("/javascript-regex.json"))

        assertTrue(cases.isNotEmpty())
        cases.forEach { case -> assertEquals("${case.pattern} in '${case.text}'", case.found, foundBy(case)) }
    }

    @Test
    fun `finds what JavaScript finds with random patterns`() {
        val cases = resource("/javascript-regex-random.jsonl").lines().filter(String::isNotEmpty)

        assertTrue(cases.isNotEmpty())
        cases.map { JSON.decodeFromString<Case>(it) }.forEach { case ->
            assertEquals("${case.pattern} in '${case.text}'", case.found, foundBy(case))
        }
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
