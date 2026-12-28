package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome

private const val ESCAPED_COMMA = """\,"""

private val STEP = Regex("""(["'])(.*?)\1|[A-Za-z0-9_]+""")
private val QUOTES = Regex("""["']+""")
private val PLACES =
    mapOf("after" to Variable.FixedOptions.Place.AFTER, "sorted" to Variable.FixedOptions.Place.SORTED)
private val TEXT_AND_VALUE = Regex("""(.+)[ \t\r\n]:[ \t\r\n](.+)""")

/**
 * The options of a custom variable. Grafana reads them from the text, because the list `options` can be empty.
 * Ported from `public/app/features/variables/custom/reducer.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun customOptions(variable: JsonObject): List<VariableOption> {
    val query = variable.text("query").orEmpty()
    return if (variable.text("valuesFormat") == "json") jsonOptions(query) else listedOptions(query)
}

// Reads `a,b` or `One : 1, Two : 2`. A comma ends an option, except after a backslash.
private fun listedOptions(query: String): List<VariableOption> {
    val ends = query.indices.filter { query[it] == ',' && !query.startsWith(ESCAPED_COMMA, it - 1) } + query.length
    val starts = listOf(0) + ends.map { it + 1 }
    return starts
        .asSequence()
        .zip(ends.asSequence()) { start, end -> query.substring(startIndex = start, endIndex = end) }
        .filter { it.isNotEmpty() }
        .map { optionOf(it.replace(oldValue = ESCAPED_COMMA, newValue = ",")) }
        .toList()
}

/**
 * The steps of an interval are words or texts in quotes, and anything between them separates them.
 * Ported from `public/app/features/variables/interval/reducer.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun intervalSteps(query: String): List<VariableOption> =
    STEP
        .findAll(query)
        .map { it.value.replace(QUOTES, "").trim() }
        .map { VariableOption(text = it, value = it) }
        .toList()

/** The steps from the list of options, or null. An old dashboard can have only this list. */
internal fun stepsOf(variable: JsonObject): String? =
    variable
        .groups("options")
        .mapNotNull { it.filledText("value") }
        .joinToString(",")
        .ifEmpty { null }

private fun optionOf(item: String): VariableOption {
    val (text, value) =
        TEXT_AND_VALUE.matchEntire(item)?.destructured
            ?: return VariableOption(text = item.trim(), value = item.trim())
    return VariableOption(text = text.trim(), value = value.trim())
}

private fun jsonOptions(query: String): List<VariableOption> =
    when (val options = decode<JsonArray>(query, subject = "The variable")) {
        is Outcome.Success -> options.value.filterIsInstance<JsonObject>().mapNotNull(::optionOf)
        is Outcome.Failure -> emptyList()
    }

private fun optionOf(item: JsonObject): VariableOption? {
    val value = item.text("value") ?: return null
    return VariableOption(text = item.text("text") ?: value, value = value, fields = item.flatTexts())
}

/** Null if the variable only has the options of its query. */
internal fun fixedOptions(variable: JsonObject): Variable.FixedOptions? {
    val options =
        variable.groups("staticOptions").mapNotNull { item ->
            optionOf(item)?.copy(fields = item.group("properties").flatTexts())
        }
    val place = PLACES[variable.text("staticOptionsOrder")] ?: Variable.FixedOptions.Place.BEFORE
    return if (options.isEmpty()) null else Variable.FixedOptions(options, place)
}

/** The texts, numbers and flags of the object, by the path to each. The order of a list is a part of the path. */
internal fun JsonObject.flatTexts(): Map<String, String> = flatTexts(this).toMap()

private fun flatTexts(element: JsonElement): List<Pair<String, String>> {
    val inner =
        when (element) {
            is JsonObject -> element.toList()
            is JsonArray -> element.mapIndexed { index, item -> "$index" to item }
            is JsonPrimitive -> emptyList()
        }
    return inner.flatMap { (name, value) ->
        if (value is JsonPrimitive) {
            listOfNotNull(value.contentOrNull?.let { name to it })
        } else {
            flatTexts(value).map { (path, text) -> "$name.$path" to text }
        }
    }
}
