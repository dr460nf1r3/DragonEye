package org.dr460nf1r3.dragoneye.core.chart.format

import org.dr460nf1r3.dragoneye.core.dashboard.model.CellStyle
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.ColumnType
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldVisibility
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex

/** The options of the field after all overrides that match it. */
internal fun FieldRules.optionsFor(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): FieldOptions =
    overrides
        .filter { it.matcher.matches(field, frame, allFrames) }
        .fold(defaults) { options, override -> options.changedBy(override.options) }

private fun Matcher.matches(
    field: Field,
    frame: Frame,
    allFrames: List<Frame>,
): Boolean =
    when (this) {
        is Matcher.ByName -> {
            name == sourceName(field, frame, allFrames) || name == field.name
        }

        is Matcher.ByRegexp -> {
            DashboardRegex.parse(pattern)?.run { regex.containsMatchIn(sourceName(field, frame, allFrames)) } == true
        }

        is Matcher.ByType -> {
            column == field.column.type()
        }

        is Matcher.ByFrameRefId -> {
            refId == frame.refId
        }
    }

private fun Column.type(): ColumnType =
    when (this) {
        is Column.Times -> ColumnType.TIME
        is Column.Numbers -> ColumnType.NUMBER
        is Column.Texts -> ColumnType.STRING
        is Column.Booleans -> ColumnType.BOOLEAN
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
        cell = merged(base = cell, override = override.cell) { style, change -> style.changedBy(change) },
        visibility = merged(base = visibility, override = override.visibility) { all, change -> all.changedBy(change) },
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
