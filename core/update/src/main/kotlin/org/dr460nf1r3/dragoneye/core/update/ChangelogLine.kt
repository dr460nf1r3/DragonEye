package org.dr460nf1r3.dragoneye.core.update

public sealed interface ChangelogLine {
    public val text: String

    public data class Heading(
        override val text: String,
    ) : ChangelogLine

    public data class Item(
        override val text: String,
    ) : ChangelogLine

    public data class Text(
        override val text: String,
    ) : ChangelogLine
}
