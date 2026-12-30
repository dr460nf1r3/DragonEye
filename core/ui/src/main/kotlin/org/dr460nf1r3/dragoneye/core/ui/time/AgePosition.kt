package org.dr460nf1r3.dragoneye.core.ui.time

/** The place of an age in a text, because a language can write its first word differently. */
public enum class AgePosition {
    /** The age stands alone or is the start of a text, for example "Vor 12 Minuten aktualisiert". */
    START,

    /** For example "Seit 11:48, vor 12 Minuten". */
    INSIDE,
}
