package org.dr460nf1r3.dragoneye.core.ui.markdown

/** A part of a line of Markdown with the marks around its [text]. */
public data class MarkdownMark(
    val kind: Kind,
    /** The place of the first sign, which belongs to the mark. */
    val start: Int,
    /** The place after the last sign. */
    val end: Int,
    val text: String,
    /** Empty for each kind except a link. */
    val address: String = "",
) {
    public enum class Kind { CODE, LINK, BOLD, ITALIC }
}
