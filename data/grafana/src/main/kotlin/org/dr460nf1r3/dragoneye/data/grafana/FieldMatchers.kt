package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher

private val COLUMN_TYPES =
    mapOf(
        "time" to ColumnType.TIME,
        "number" to ColumnType.NUMBER,
        "string" to ColumnType.STRING,
        "boolean" to ColumnType.BOOLEAN,
    )
private val SPECIAL_CHARACTER = Regex("""[\\^$.*+?()\[\]\{\}|/]""")

/**
 * One matcher of Grafana can have several names, and each of them becomes a matcher here.
 * Ported from `packages/grafana-data/src/transformations/matchers/nameMatcher.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun matchersOf(matcher: JsonObject): List<Matcher> {
    val option = matcher.text("options")
    val group = matcher.group("options")
    val names = group.texts("names")
    return when (matcher.text("id")) {
        "byName" -> {
            listOfNotNull(option?.let(Matcher::ByName))
        }

        "byNames" -> {
            if (group.text("mode") == "exclude") listOf(allExcept(names)) else names.map(Matcher::ByName)
        }

        "byRegexp" -> {
            listOfNotNull(option?.let(Matcher::ByRegexp))
        }

        "byRegexpOrNames" -> {
            listOfNotNull(group.filledText("pattern")?.let(Matcher::ByRegexp)) +
                names.map(Matcher::ByName)
        }

        "byType" -> {
            listOfNotNull(COLUMN_TYPES[option]?.let(Matcher::ByType))
        }

        "byFrameRefID" -> {
            listOfNotNull(option?.let(Matcher::ByFrameRefId))
        }

        else -> {
            emptyList()
        }
    }
}

// Grafana saves this when the user isolates a series in the legend. A graph without its time column would be empty.
private fun allExcept(names: List<String>): Matcher {
    val alternatives =
        (names + "Time").joinToString("|") { name -> name.replace(SPECIAL_CHARACTER) { "\\${it.value}" } }
    return Matcher.ByRegexp("/^(?!(?:$alternatives)$)/")
}
