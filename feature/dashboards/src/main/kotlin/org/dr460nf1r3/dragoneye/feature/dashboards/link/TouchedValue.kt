package org.dr460nf1r3.dragoneye.feature.dashboards.link

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.dr460nf1r3.dragoneye.core.dashboard.links.resolvedLinks
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataPoint

/** The value of a chart that the user touched, while its links are open. */
internal class TouchedValue {
    private val touched = MutableStateFlow<PointedValue?>(null)

    /** Null while no links are open. */
    val value: StateFlow<PointedValue?> = touched.asStateFlow()

    fun show(point: DataPoint) {
        touched.value = PointedValue(name = point.seriesName, text = point.text, links = point.resolvedLinks())
    }

    fun close() {
        touched.value = null
    }
}
