package org.dr460nf1r3.dragoneye.core.dashboard.model

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
public data class NewsItems(
    /** The server of the feed, with its port if this is not the usual one. */
    val host: String,
    val entries: List<Entry> = emptyList(),
    val problem: Problem? = null,
) : PanelItems {
    /** The [title] and the [text] have no markup. */
    @Serializable
    public data class Entry(
        val title: String,
        val text: String,
        @Serializable(InstantSerializer::class)
        val date: Instant?,
        /** Null if the entry has no link that a browser can open. */
        val target: ResolvedLink.Target?,
    )

    public enum class Problem {
        /** The user did not permit the host yet. */
        LOCKED,
        NO_ADDRESS,

        /** The address does not start with `https://`. */
        NOT_ENCRYPTED,
        UNREACHABLE,

        /** The server gave an error, or a redirect that leads nowhere. */
        REFUSED,
        TOO_LARGE,
        NO_FEED,
    }
}
