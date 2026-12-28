package org.dr460nf1r3.dragoneye.core.chart.draw

import org.dr460nf1r3.dragoneye.core.dashboard.model.PieChartContent.Part

/** The [labels] are the texts inside the slices. The slice with the key [selected] stands out by the [emphasis]. */
internal data class PieLook(
    val labels: Set<Part>,
    val selected: String? = null,
    val emphasis: Float = 0f,
)
