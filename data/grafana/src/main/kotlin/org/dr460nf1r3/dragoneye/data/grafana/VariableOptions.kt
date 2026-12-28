package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption
import org.dr460nf1r3.dragoneye.core.model.Outcome

// A comma ends an option, except after a backslash.
private val OPTION = Regex("""(?:\\,|[^,])+""")

private val STEP = Regex("""(["'])(.*?)\1|[A-Za-z0-9_]+""")
private val QUOTES = Regex("""["']+""")
private val TEXT_AND_VALUE = Regex("""(.+)[ \t\r\n]:[ \t\r\n](.+)""")

/**
 * The options of a custom variable. Grafana reads them from the text, because the list `options` can be empty.
 * Ported from `public/app/features/variables/custom/reducer.ts` of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun customOptions(variable: JsonObject): List<VariableOption> {
    val query = variable.text("query").orEmpty()
    return if (variable.text("valuesFormat") == "json") jsonOptions(query) else listedOptions(query)
}

// Reads `a,b` or `One : 1, Two : 2`.
private fun listedOptions(query: String): List<VariableOption> =
    OPTION
        .findAll(query)
        .map { optionOf(it.value.replace(oldValue = "\\,", newValue = ",")) }
        .toList()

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
    return VariableOption(text = item.text("text") ?: value, value = value)
}
