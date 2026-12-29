package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import kotlinx.serialization.json.JsonObject
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.time.ZoneId

/**
 * The [query] of a data source whose language the app does not know, with the values of the variables. The app cannot
 * tell where a string of it starts, so a free value can only be a word. Only the data source knows how a list looks,
 * for example with quotes and commas, so a variable with several values needs a format.
 */
internal fun Interpolation.foreignQuery(query: JsonObject): Outcome<JsonObject> {
    val ambiguous = query.texts().firstNotNullOfOrNull(::ambiguousIn)
    val writers = mutableListOf<ForeignWriter>()
    var isComplete = true
    val written =
        query.withTexts { text ->
            val writer = ForeignWriter(zone).also(writers::add)
            isComplete = write(text, writer) && isComplete
            writer.toString()
        }
    val refused = writers.flatMapTo(mutableSetOf()) { it.refused }
    return when {
        ambiguous != null -> Outcome.Failure(StackError.SeveralValues(ambiguous))
        !isComplete -> Outcome.Failure(StackError.TextTooLong)
        refused.isNotEmpty() -> Outcome.Failure(StackError.ValueRefused(refused))
        else -> Outcome.Success(written)
    }
}

private fun Interpolation.ambiguousIn(text: String): String? =
    referencesIn(text)
        .filter { it.format == null }
        .firstOrNull { reference -> valueOf(reference)?.run { fixedText == null && values.size > 1 } == true }
        ?.name

private class ForeignWriter(
    zone: ZoneId,
) : TextWriter(ValueFormat.GLOB::format, zone) {
    val refused = mutableSetOf<String>()

    override fun textOf(
        value: ReferencedValue,
        reference: Reference,
    ): String {
        if (value.isFree && !value.isWord) refused += value.name
        return super.textOf(value, reference)
    }

    override fun addressOf(
        text: String,
        reference: Reference,
    ): String = text.also { refused += reference.name }
}
