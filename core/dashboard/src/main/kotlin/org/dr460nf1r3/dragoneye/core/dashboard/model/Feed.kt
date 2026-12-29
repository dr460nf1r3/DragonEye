package org.dr460nf1r3.dragoneye.core.dashboard.model

import java.time.Instant

/** The answer for a feed. The [host] is the last one that the app asked, or the one that it is not permitted to ask. */
public data class Feed(
    val host: String,
    val entries: List<Entry> = emptyList(),
    val problem: NewsItems.Problem? = null,
) {
    /** The [title] and the [text] have no markup. The [link] is empty if the entry has none. */
    public data class Entry(
        val title: String,
        val text: String,
        val date: Instant?,
        val link: String,
    )
}
