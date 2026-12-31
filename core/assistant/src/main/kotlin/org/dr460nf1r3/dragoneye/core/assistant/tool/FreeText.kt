package org.dr460nf1r3.dragoneye.core.assistant.tool

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.model.hasHiddenSign

/** The signs of a text that has several lines in its form. */
internal const val LINE_SIGNS = "\n\t"

/**
 * The same [text] of the model, which the app writes after a confirmation. It fails if the user could not read all of
 * it on the card. The [name] is for the reason, and [permitted] has the control characters that the form of the text
 * has too.
 */
internal fun freeText(
    name: String,
    text: String,
    permitted: String = "",
): String {
    val limit = AssistantLimits.FREE_TEXT_CHARACTERS
    if (text.length > limit) fail("The $name is longer than $limit characters.")
    if (hasHiddenSign(text) || text.any { it.isISOControl() && it !in permitted }) {
        fail("The $name has a control character or a hidden character. Write it without them.")
    }
    return text
}

/** The matchers that the app writes after a confirmation. An escape can give a hidden sign too. */
internal fun writtenMatchersIn(texts: List<String>): List<LabelMatcher> {
    texts.forEach { freeText(name = "matcher", text = it) }
    return matchersIn(texts).onEach { freeText(name = "matcher", text = it.name + it.value) }
}
