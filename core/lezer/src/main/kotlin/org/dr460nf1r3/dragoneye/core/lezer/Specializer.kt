package org.dr460nf1r3.dragoneye.core.lezer

/** The meaning of a word, or null if it is only a word. */
public fun interface Specializer {
    /** With [canShift], the meaning can depend on the terms that the grammar permits at the place of the word. */
    public fun find(
        word: String,
        canShift: (Int) -> Boolean,
    ): Meaning?

    /** The [term] replaces the word, or the parser tries both if [isAlternative]. */
    public data class Meaning(
        val term: Int,
        val isAlternative: Boolean,
    )
}
