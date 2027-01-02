package org.dr460nf1r3.dragoneye.feature.alerts.action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.feature.alerts.feed.AlertFeed

/** The actions on the alerts of a [feed], for each screen that shows some of them. */
internal open class FeedActionsViewModel(
    protected val feed: AlertFeed,
    private val control: AlertControl,
) : ViewModel() {
    val actions: StateFlow<ActionState> = control.state

    fun refresh() {
        feed.refresh()
    }

    fun handle(event: ActionEvent) {
        viewModelScope.launch { control.handle(event, feed) }
    }
}
