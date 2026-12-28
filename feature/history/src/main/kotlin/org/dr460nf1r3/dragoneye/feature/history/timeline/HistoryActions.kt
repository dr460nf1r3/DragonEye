package org.dr460nf1r3.dragoneye.feature.history.timeline

import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.navigation.CommonLinks
import org.dr460nf1r3.dragoneye.feature.history.filter.HistoryPeriod

internal data class HistoryActions(
    val onBack: () -> Unit = {},
    val common: CommonLinks = CommonLinks(),
    val onRefresh: () -> Unit = {},
    val onLoadMore: (start: Long) -> Unit = {},
    val onShow: (HistoryPeriod) -> Unit = {},
    val onAdd: (LabelMatcher) -> Unit = {},
    val onRemove: (LabelMatcher) -> Unit = {},
    val onOpenAlert: (Fingerprint) -> Unit = {},
    /** Opens the history of only this alert. */
    val onOpenHistory: (Fingerprint) -> Unit = {},
)
