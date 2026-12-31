package org.dr460nf1r3.dragoneye.assistant

import org.dr460nf1r3.dragoneye.core.assistant.engine.SuggestionWrites
import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites

/** Connects the forms of all features with the suggestions of the assistant, which none of them knows. */
internal class SuggestionFormWrites(
    private val suggestions: SuggestionWrites,
) : PrefilledWrites {
    override suspend fun <T> write(
        origin: FormOrigin?,
        isSaved: (T) -> Boolean,
        write: suspend () -> Outcome<T>,
    ): Outcome<T> {
        val form = origin?.toForm() ?: return write()
        return suggestions.write(chat = form.chat, id = form.suggestion, isSaved = isSaved, write = write)
    }
}
