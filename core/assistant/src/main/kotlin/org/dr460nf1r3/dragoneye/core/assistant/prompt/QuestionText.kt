package org.dr460nf1r3.dragoneye.core.assistant.prompt

import org.dr460nf1r3.dragoneye.core.assistant.Moments
import org.dr460nf1r3.dragoneye.core.assistant.note
import org.dr460nf1r3.dragoneye.core.assistant.tool.asData
import org.dr460nf1r3.dragoneye.core.assistant.tool.withoutMarks

/**
 * The message for the model with a question. The time is in each one, because a kept chat can continue days later. The
 * prompt has no time, so a server can keep the prompt in its cache.
 */
internal fun questionText(
    question: String,
    context: ScreenContext,
    notes: List<String>,
    moments: Moments,
): String {
    val app =
        (listOf(moments.note()) + notes.map(::withoutMarks))
            .joinToString("\n", prefix = "<app>\n", postfix = "\n</app>")
    val screen = context.text(moments)?.let { asData(source = "screen", "The user sees this screen: $it") }
    return listOfNotNull(app, screen, question).joinToString("\n\n")
}
