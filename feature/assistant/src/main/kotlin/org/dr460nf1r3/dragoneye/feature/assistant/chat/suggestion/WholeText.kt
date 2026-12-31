package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.model.visibleQuery
import org.dr460nf1r3.dragoneye.core.model.visibleWhole

// A text of the model is shorter also with a number for each sign, and a Fact has room for the mark of a cut.
private const val LONGEST_VALUE = 8_000

/** The user confirms these values, so the card shows more of them than a list does. Only an extreme text has a cut. */
internal fun wholeText(text: String): String = visibleWhole(text, LONGEST_VALUE)

internal fun wholeName(text: String): String = visibleName(text, LONGEST_VALUE)

internal fun wholeQuery(text: String): String = visibleQuery(text, LONGEST_VALUE)
