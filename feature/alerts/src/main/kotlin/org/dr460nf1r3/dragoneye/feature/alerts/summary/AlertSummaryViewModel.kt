package org.dr460nf1r3.dragoneye.feature.alerts.summary

import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.feature.alerts.action.AlertControl
import org.dr460nf1r3.dragoneye.feature.alerts.action.FeedActionsViewModel
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed
import javax.inject.Inject

/** What the alerts on the screen of another feature are now, and the actions on them. */
@HiltViewModel
internal class AlertSummaryViewModel
    @Inject
    constructor(
        feed: AlertFeed,
        control: AlertControl,
    ) : FeedActionsViewModel(feed, control) {
        val state: StateFlow<AlertFeed.State> =
            feed.states().stateIn(viewModelScope, KEEP_FOR_ROTATION, AlertFeed.State.Loading)
    }
