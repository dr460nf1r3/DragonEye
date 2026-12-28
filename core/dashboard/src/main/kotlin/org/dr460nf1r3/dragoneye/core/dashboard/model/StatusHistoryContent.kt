package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable

private const val DEFAULT_SHARE = 0.9

/**
 * One block for each sample. The [columnWidth] and the [rowHeight] are the shares of the space that a block fills.
 * The [rowsPerPage] is null for a panel without pages.
 */
@Serializable
public data class StatusHistoryContent(
    val legend: LegendOptions,
    val columnWidth: Double = DEFAULT_SHARE,
    val rowHeight: Double = DEFAULT_SHARE,
    val valueVisibility: PanelContent.StateTimeline.ValueVisibility = PanelContent.StateTimeline.ValueVisibility.AUTO,
    val rowsPerPage: Int? = null,
) : PanelContent.Plot
