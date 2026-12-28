package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.GraphStyle.Stacking.Mode
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.Orientation
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent.StateTimeline.ValueVisibility

/**
 * A group of bars for each category. The [category] is the name of the field with the categories. Null is the first
 * field with texts, or else the first one with times.
 */
@Serializable
public data class BarChartContent(
    val legend: LegendOptions,
    val category: String? = null,
    val orientation: Orientation = Orientation.AUTO,
    val stacking: Mode = Mode.NONE,
    /** The part of its space that a group fills, from 0 to 1. */
    val groupWidth: Double = 0.7,
    /** The part of its space in the group that a bar fills, from 0 to 1. */
    val barWidth: Double = 0.97,
    /** The radius of the end of a bar as a part of its width. */
    val radius: Double = 0.0,
    val valueVisibility: ValueVisibility = ValueVisibility.AUTO,
    /** The bars of a category have the color that this field has for it. */
    val colorField: String? = null,
    /** The most characters of the label of a category. */
    val longestLabel: Int? = null,
    /** The pixels between two labels. A negative number counts from the last category. */
    val labelDistance: Int = 0,
) : PanelContent.Plot
