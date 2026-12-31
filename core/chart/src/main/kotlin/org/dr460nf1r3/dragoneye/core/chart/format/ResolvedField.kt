package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.fields.matches
import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.PointStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds.Mode

/**
 * The options of the field after all overrides that match it. A change of the query, for example by a transformation,
 * wins over the panel.
 * Ported from applyFieldOverrides and setFieldConfigDefaults in packages/grafana-data/src/field/fieldOverrides.ts of
 * Grafana 13.4.0 (Apache-2.0).
 */
internal fun FieldRules.optionsFor(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): FieldOptions {
    val matching = overrides.filter { it.matcher.matches(field, frame, allFrames) }.map { it.options }
    val allLinks = listOfNotNull(field.options.links, defaults.links)
    val base =
        defaults
            .changedBy(field.options.withBaseOf(defaults.thresholds))
            .copy(links = if (allLinks.isEmpty()) null else allLinks.flatten())
    val options = matching.fold(base, FieldOptions::changedBy)
    return options.copy(
        mappings = matching.fromLastToFirst { it.mappings }?.plus(base.mappings.orEmpty()) ?: base.mappings,
        links = matching.fromLastToFirst { it.links }?.plus(base.links.orEmpty()) ?: base.links,
        cell = options.cell?.run { copy(footer = matching.fromLastToFirst { it.cell?.footer } ?: footer) },
    )
}

private fun <T> List<FieldOptions>.fromLastToFirst(entries: (FieldOptions) -> List<T>?): List<T>? =
    mapNotNull(entries).run { if (isEmpty()) null else asReversed().flatten() }

private fun FieldOptions.withBaseOf(panel: Thresholds?): FieldOptions {
    val own = thresholds
    val hasBase = own == null || own.mode != Mode.ABSOLUTE || own.steps.any { it.start == null }
    val base = panel?.run { if (mode == Mode.ABSOLUTE) steps.find { it.start == null } else null }
    return if (hasBase || base == null) this else copy(thresholds = own.copy(steps = listOf(base) + own.steps))
}

private fun FieldOptions.changedBy(override: FieldOptions) =
    FieldOptions(
        unit = override.unit ?: unit,
        decimals = override.decimals ?: decimals,
        min = override.min ?: min,
        max = override.max ?: max,
        thresholds = override.thresholds ?: thresholds,
        mappings = override.mappings ?: mappings,
        displayName = override.displayName ?: displayName,
        noValue = override.noValue ?: noValue,
        color = override.color ?: color,
        graph = merged(base = graph, override = override.graph) { style, change -> style.changedBy(change) },
        points = merged(base = points, override = override.points) { style, change -> style.changedBy(change) },
        cell = merged(base = cell, override = override.cell) { style, change -> style.changedBy(change) },
        visibility = merged(base = visibility, override = override.visibility) { all, change -> all.changedBy(change) },
        hasOwnRange = override.hasOwnRange ?: hasOwnRange,
        links = override.links ?: links,
    )

private fun CellStyle.changedBy(override: CellStyle) =
    CellStyle(
        look = override.look ?: look,
        alignment = override.alignment ?: alignment,
        width = override.width ?: width,
        minWidth = override.minWidth ?: minWidth,
        isHeaderHidden = override.isHeaderHidden ?: isHeaderHidden,
        isWrapped = override.isWrapped ?: isWrapped,
        isFilterable = override.isFilterable ?: isFilterable,
        footer = override.footer ?: footer,
    )

private fun FieldVisibility.changedBy(override: FieldVisibility) =
    FieldVisibility(
        isHidden = override.isHidden ?: isHidden,
        isHiddenInLegend = override.isHiddenInLegend ?: isHiddenInLegend,
        isHiddenInTooltip = override.isHiddenInTooltip ?: isHiddenInTooltip,
    )

private fun GraphStyle.changedBy(override: GraphStyle) =
    GraphStyle(
        drawing = override.drawing ?: drawing,
        interpolation = override.interpolation ?: interpolation,
        lineWidth = override.lineWidth ?: lineWidth,
        fillOpacity = override.fillOpacity ?: fillOpacity,
        points = override.points ?: points,
        gaps = override.gaps ?: gaps,
        stacking = override.stacking ?: stacking,
        axis = merged(base = axis, override = override.axis) { style, change -> style.changedBy(change) },
        thresholds = override.thresholds ?: thresholds,
        transform = override.transform ?: transform,
        longestStepMilliseconds = override.longestStepMilliseconds ?: longestStepMilliseconds,
    )

private fun PointStyle.changedBy(override: PointStyle) =
    PointStyle(
        marks = override.marks ?: marks,
        shape = override.shape ?: shape,
        diameter = override.diameter ?: diameter,
        smallest = override.smallest ?: smallest,
        largest = override.largest ?: largest,
        outlineWidth = override.outlineWidth ?: outlineWidth,
        line = override.line ?: line,
    )

private fun GraphStyle.Axis.changedBy(override: GraphStyle.Axis) =
    GraphStyle.Axis(
        placement = override.placement ?: placement,
        label = override.label ?: label,
        softMin = override.softMin ?: softMin,
        softMax = override.softMax ?: softMax,
        scale = override.scale ?: scale,
        hasCenteredZero = override.hasCenteredZero ?: hasCenteredZero,
    )

private fun <T : Any> merged(
    base: T?,
    override: T?,
    merge: (T, T) -> T,
): T? = if (base != null && override != null) merge(base, override) else override ?: base
