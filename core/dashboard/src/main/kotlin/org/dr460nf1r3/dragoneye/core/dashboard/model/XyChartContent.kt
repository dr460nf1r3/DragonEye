package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher

/** The numbers of one field against those of another one. */
@Serializable
public data class XyChartContent(
    val legend: LegendOptions,
    val mapping: Mapping = Mapping.AUTO,
    val series: List<Series> = listOf(Series()),
) : PanelContent.Plot {
    /** With [AUTO], each field with numbers is a series. With [MANUAL], each entry of the options is only one. */
    public enum class Mapping { AUTO, MANUAL }

    /** Where the values come from. Null for the axes is each field with numbers, and for the rest no field. */
    @Serializable
    public data class Series(
        val name: String? = null,
        /** The place of the frame in the result, or null for each frame. */
        val frame: Int? = null,
        val x: Matcher? = null,
        val y: Matcher? = null,
        val size: Matcher? = null,
        val color: Matcher? = null,
    )
}
