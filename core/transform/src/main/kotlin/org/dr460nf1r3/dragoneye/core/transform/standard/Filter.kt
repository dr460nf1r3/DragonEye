package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matcherOf
import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.TransformationProblem
import org.dr460nf1r3.dragoneye.core.transform.frameFilterOf
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * One matcher keeps fields or frames, and another one removes them.
 * Ported from packages/grafana-data/src/transformations/transformers/filter.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class FilterOptions(
    val include: JsonObject? = null,
    val exclude: JsonObject? = null,
)

private val FRAME_MATCHERS = setOf("byRefId", "byName")

internal val FILTER_FIELDS: StepReader =
    stepWith<FilterOptions> { frames, _ ->
        frames.withFields(include = include?.let(::fieldMatcherOf), exclude = exclude?.let(::fieldMatcherOf))
    }

internal val FILTER_FRAMES: StepReader =
    stepWith<FilterOptions> { frames, _ ->
        frames.selected(include = include?.let(::frameMatcherOf), exclude = exclude?.let(::frameMatcherOf))
    }

/** Keeps the included fields without the excluded ones. A frame without a field is left out. */
internal fun List<Frame>.withFields(
    include: Matcher?,
    exclude: Matcher?,
): List<Frame> =
    if (include == null && exclude == null) {
        this
    } else {
        map { frame ->
            frame.copy(
                fields =
                    frame.fields.filter { field ->
                        exclude?.matches(field, frame, this) != true && include?.matches(field, frame, this) != false
                    },
            )
        }.filter { it.fields.isNotEmpty() }
    }

internal fun List<Frame>.selected(
    include: ((Frame) -> Boolean)?,
    exclude: ((Frame) -> Boolean)?,
): List<Frame> = filter { exclude?.invoke(it) != true && include?.invoke(it) != false }

/** Changes each field that the [target] finds, and leaves the others. */
internal fun List<Frame>.withChanged(
    target: Matcher,
    change: (Field) -> Field,
): List<Frame> =
    map { frame ->
        frame.copy(fields = frame.fields.map { if (target.matches(it, frame, this)) change(it) else it })
    }

/** The matcher of the options. Throws a [TransformationProblem] if Grafana does not have it. */
internal fun fieldMatcherOf(config: JsonObject): Matcher =
    matcherOf(config) ?: throw TransformationProblem("Unknown field matcher: ${config.id.orEmpty()}")

private fun frameMatcherOf(config: JsonObject): (Frame) -> Boolean =
    if (config.id in FRAME_MATCHERS) {
        frameFilterOf(config)
    } else {
        throw TransformationProblem("Unknown frame matcher: ${config.id.orEmpty()}")
    }

private val JsonObject.id: String? get() = (this["id"] as? JsonPrimitive)?.contentOrNull
