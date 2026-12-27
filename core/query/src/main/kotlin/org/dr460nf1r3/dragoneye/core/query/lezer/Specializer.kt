package org.dr460nf1r3.dragoneye.core.query.lezer

/** The meaning of a word, or null if it is only a word. */
internal fun interface Specializer {
    fun find(
        word: String,
        stack: ParseStack,
    ): Meaning?

    /** The [term] replaces the word, or the parser tries both if [isAlternative]. */
    data class Meaning(
        val term: Int,
        val isAlternative: Boolean,
    )
}
