package org.dr460nf1r3.dragoneye.feature.query.listing

import androidx.lifecycle.ViewModel
import org.dr460nf1r3.dragoneye.core.ui.feed.ProfileFeed

/** What the view model of each list can do with its [feed]. */
internal abstract class RefreshableModel : ViewModel() {
    protected abstract val feed: ProfileFeed<*>

    fun refresh() {
        feed.refresh()
    }

    /** The user can solve a problem on another screen, for example with a login. */
    fun retryProblem() {
        feed.retryProblem()
    }
}
