package org.dr460nf1r3.dragoneye.feature.dashboards.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.ui.navigation.Prefill

/** The [panel] is the value of a `PanelKey`. With a [prefill], the form of an annotation is open over the panel. */
@Serializable
data class FullScreenPanelKey(
    val uid: String,
    val panel: String,
    /** What a link to the panel says about the time and the variables. */
    val start: DashboardStart = DashboardStart(),
    val prefill: Prefill<AnnotationContent>? = null,
) : NavKey
