package org.dr460nf1r3.dragoneye.core.wear

import org.dr460nf1r3.dragoneye.core.model.Profile

/** What is left to do for the watch. */
internal data class Correction(
    /** The profiles whose alerts the watch still needs. */
    val unread: List<Profile>,
    /** False if Google Play services did not take something, so it has to run again. */
    val isDone: Boolean,
)
