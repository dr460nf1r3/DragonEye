package org.dr460nf1r3.dragoneye.core.dashboard.fields

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.RefusedRegex
import org.dr460nf1r3.dragoneye.core.dashboard.model.ValueMapping
import org.dr460nf1r3.dragoneye.core.dashboard.model.XyChartContent
import org.dr460nf1r3.dragoneye.core.dashboard.regex.SlowRegexException
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

/**
 * Runs each regular expression that the drawing of the panel uses, for the names and the texts of this [data]. The
 * drawing itself runs on the main thread, where a slow expression would stop the app.
 */
internal fun Panel.checked(data: PanelData): PanelData {
    val options = listOf(fields.defaults) + fields.overrides.map { it.options } + data.fields.map { it.options }
    val names = data.frames.asSequence().flatMap { frame -> frame.fields.map { sourceName(it, frame, data.frames) } }
    val refused =
        (fields.overrides.flatMap { it.matcher.expressions() } + content.fieldExpressions).refusedFor(names) +
            options
                .asSequence()
                .flatMap { it.mappings.orEmpty() }
                .expressions()
                .refusedFor(data.texts)
    return if (refused.isEmpty()) data else data.copy(refusedRegexes = refused.distinct())
}

/** The rules without the overrides that need one of the [refused] expressions. */
public fun FieldRules.without(refused: List<RefusedRegex>): FieldRules =
    copy(overrides = overrides.filterNot { override -> override.matcher.needs(refused) })

/** Whether the matcher has one of the [refused] expressions, so nothing can ask it for a field. */
public fun Matcher.needs(refused: List<RefusedRegex>): Boolean = expressions().any { it isIn refused }

/** The options without the mappings that need one of the [refused] expressions. */
public fun FieldOptions.without(refused: List<RefusedRegex>): FieldOptions =
    copy(mappings = mappings?.filterNot { it is ValueMapping.Pattern && it.pattern isIn refused })

private infix fun String.isIn(refused: List<RefusedRegex>): Boolean = refused.any { it.expression == this }

private val PanelData.fields: List<Field> get() = frames.flatMap { it.fields }

private val PanelData.texts: Sequence<String>
    get() =
        fields
            .asSequence()
            .map { it.column }
            .filterIsInstance<Column.Texts>()
            .flatMap { it.values }
            .filterNotNull()

private fun Matcher.expressions(): List<String> =
    when (this) {
        is Matcher.ByRegexp -> listOf(pattern)

        is Matcher.AnyOf -> matchers.flatMap { it.expressions() }

        is Matcher.ByName,
        is Matcher.ByNames,
        is Matcher.ByType,
        is Matcher.ByTypes,
        is Matcher.ByFrameRefId,
        is Matcher.ByValue,
        Matcher.First,
        Matcher.FirstTime,
        -> emptyList()
    }

private fun Sequence<ValueMapping>.expressions(): List<String> =
    filterIsInstance<ValueMapping.Pattern>().map { it.pattern }.toList()

private val PanelContent.fieldExpressions: List<String>
    get() {
        val reduce =
            (this as? PanelContent.Stat)?.reduce
                ?: (this as? PanelContent.Gauge)?.reduce
                ?: (this as? PanelContent.BarGauge)?.reduce
        val matchers =
            (this as? XyChartContent)?.series.orEmpty().flatMap { listOfNotNull(it.x, it.y, it.size, it.color) }
        return listOfNotNull(reduce?.fields).filter(String::isNotEmpty) + matchers.flatMap { it.expressions() }
    }

private fun List<String>.refusedFor(texts: Sequence<String>): List<RefusedRegex> =
    distinct().mapNotNull { expression ->
        val isSlow = DashboardRegex.parse(expression)?.isSlowFor(texts)
        if (isSlow == false) null else RefusedRegex(expression, isSlow = isSlow == true)
    }

private fun DashboardRegex.isSlowFor(texts: Sequence<String>): Boolean =
    try {
        texts.forEach(::finds)
        false
    } catch (_: SlowRegexException) {
        true
    }
