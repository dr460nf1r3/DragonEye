package org.dr460nf1r3.dragoneye.core.ui.share

import androidx.compose.runtime.Immutable

/** What the share sheet of Android gets. */
@Immutable
public sealed interface ShareContent {
    /** The subject of a mail and the name in the share sheet. */
    public val title: String

    public data class Words(
        override val title: String,
        val text: String,
    ) : ShareContent

    /** The [address] is one of `SharedFiles`, and [type] is a media type. */
    public data class Document(
        override val title: String,
        val address: String,
        val type: String,
    ) : ShareContent
}
