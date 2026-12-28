package org.dr460nf1r3.dragoneye.data.news

import org.dr460nf1r3.dragoneye.core.dashboard.model.Feed
import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems

/** What one request gave. */
internal sealed interface FeedAnswer {
    data class Entries(
        val entries: List<Feed.Entry>,
    ) : FeedAnswer

    data class Redirect(
        val location: String,
    ) : FeedAnswer

    data class Failure(
        val problem: NewsItems.Problem,
    ) : FeedAnswer
}
