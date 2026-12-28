package org.dr460nf1r3.dragoneye.data.news

import org.dr460nf1r3.dragoneye.core.dashboard.model.NewsItems
import java.nio.charset.Charset

/** What one request gave. */
internal sealed interface FeedAnswer {
    /** The body, with the [charset] that the server names. */
    class Document(
        private val bytes: ByteArray,
        private val charset: Charset?,
    ) : FeedAnswer {
        fun text(): String = decoded(bytes, charset)
    }

    data class Redirect(
        val location: String,
    ) : FeedAnswer

    data class Failure(
        val problem: NewsItems.Problem,
    ) : FeedAnswer
}
