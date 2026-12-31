package org.dr460nf1r3.dragoneye.core.dashboard.execution

import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.AnnotationListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardItems
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardListContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData

/** False for a list whose old rows would mislead, so there is no reason to read it for the offline view. */
internal val Panel.isKeepable: Boolean
    get() = sentTargets.isNotEmpty() || content is DashboardListContent || content is AnnotationListContent

/** An old alert is misleading, and a feed is not data of the stack. A new type of rows needs its place here. */
internal val PanelData.isKeepable: Boolean
    get() = items == null || items is DashboardItems || items is AnnotationItems
