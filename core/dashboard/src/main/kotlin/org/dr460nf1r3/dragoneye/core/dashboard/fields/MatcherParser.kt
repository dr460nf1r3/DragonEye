package org.dr460nf1r3.dragoneye.core.dashboard.fields

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Comparison
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher

private val JSON = Json { ignoreUnknownKeys = true }

private val COLUMN_TYPES =
    mapOf(
        "time" to ColumnType.TIME,
        "number" to ColumnType.NUMBER,
        "string" to ColumnType.STRING,
        "boolean" to ColumnType.BOOLEAN,
        "nestedFrames" to ColumnType.NESTED,
    )

private val COMPARISONS =
    mapOf(
        "==" to Comparison.EQUAL,
        "!=" to Comparison.NOT_EQUAL,
        ">" to Comparison.GREATER,
        ">=" to Comparison.GREATER_OR_EQUAL,
        "<" to Comparison.LOWER,
        "<=" to Comparison.LOWER_OR_EQUAL,
    )

private typealias OptionReader = (JsonElement) -> Matcher?

private val READERS: Map<String, OptionReader> =
    mapOf(
        "byName" to { options -> options.text?.let(Matcher::ByName) },
        "byRegexp" to { options -> options.text?.let(Matcher::ByRegexp) },
        "byType" to { options -> COLUMN_TYPES[options.text]?.let(Matcher::ByType) },
        "byFrameRefID" to { options -> options.text?.let(Matcher::ByFrameRefId) },
        "numeric" to { _ -> Matcher.ByType(ColumnType.NUMBER) },
        "time" to { _ -> Matcher.ByType(ColumnType.TIME) },
        "first" to { _ -> Matcher.First },
        "firstTimeField" to { _ -> Matcher.FirstTime },
        "byNames" to { options -> JSON.decodeFromJsonElement<NameMatcherOptions>(options).byNames() },
        "byRegexpOrNames" to { options -> JSON.decodeFromJsonElement<NameMatcherOptions>(options).byRegexpOrNames() },
        "byTypes" to { options ->
            Matcher.ByTypes(JSON.decodeFromJsonElement<Set<String>>(options).mapNotNull(COLUMN_TYPES::get).toSet())
        },
        "byValue" to { options -> JSON.decodeFromJsonElement<ValueMatcherOptions>(options).byValue() },
    )

/**
 * The matcher of an override or of a transformation. Null if the app does not know it or cannot read its options.
 * Ported from packages/grafana-data/src/transformations/matchers.ts of Grafana 13.4.0 (Apache-2.0).
 */
public fun matcherOf(config: JsonObject): Matcher? =
    try {
        READERS[config["id"]?.text]?.invoke(config["options"] ?: JsonNull)
    } catch (_: SerializationException) {
        null
    }

private val JsonElement.text: String? get() = (this as? JsonPrimitive)?.contentOrNull

private fun NameMatcherOptions.byNames() = Matcher.ByNames(names.orEmpty(), isExcluding = mode == "exclude")

private fun NameMatcherOptions.byRegexpOrNames(): Matcher {
    val byRegexp = pattern?.ifEmpty { null }?.let(Matcher::ByRegexp)
    return Matcher.AnyOf(listOfNotNull(Matcher.ByNames(names.orEmpty()), byRegexp))
}

private fun ValueMatcherOptions.byValue(): Matcher? {
    val calculation = calculationOf(reducer)
    val comparison = COMPARISONS[op ?: "=="]
    return if (calculation == null || comparison == null) {
        null
    } else {
        Matcher.ByValue(calculation = calculation, comparison = comparison, value = value)
    }
}
