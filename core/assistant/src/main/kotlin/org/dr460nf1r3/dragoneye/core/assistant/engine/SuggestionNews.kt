package org.dr460nf1r3.dragoneye.core.assistant.engine

import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.forModel
import org.dr460nf1r3.dragoneye.core.assistant.tool.shortLine

/** What the user did with the suggestions since the last message, for the next one. Nothing is sent only for this. */
internal fun Chat.news(): List<String> {
    val results =
        suggestions()
            .filter { it.told != it.result() }
            .map { "Suggestion ${it.id.value} (${it.action.forModel()}): ${it.result()}" }
    return results + listOfNotNull(unfinishedAnswer())
}

/** The model knows each result now. */
internal fun Chat.withNewsTold(): Chat =
    copy(turns = turns.map { turn -> turn.copy(suggestions = turn.suggestions.map { it.copy(told = it.result()) }) })

// The model does not have the part of an answer that arrived before a stop, but the user can ask about it.
private fun Chat.unfinishedAnswer(): String? =
    turns.lastOrNull()?.takeIf { it.end != TurnEnd.Completed && it.partial.isNotBlank() }?.let {
        "Your last answer ended before it was complete. The user saw this part: ${shortLine(it.partial)}"
    }

private fun Suggestion.result(): String =
    when (val status = status) {
        is SuggestionStatus.Open -> {
            "still open, and nothing is changed." + status.error?.let { " ${it.forModel()}" }.orEmpty()
        }

        is SuggestionStatus.NeedsConfirmation -> {
            "still open, and nothing is changed. It needs a second confirmation because of ${status.alerts} alerts."
        }

        SuggestionStatus.Running -> {
            "the app carries it out now, and the result is not known."
        }

        is SuggestionStatus.Done -> {
            "the user confirmed it, and the app carried it out."
        }

        is SuggestionStatus.Failed -> {
            "the user confirmed it, but it failed. ${status.error?.forModel() ?: "The result is not known."}"
        }

        is SuggestionStatus.Refused -> {
            "the app refused it (${status.reason}), and nothing is changed."
        }

        SuggestionStatus.Dismissed -> {
            "the user dismissed it, and nothing is changed."
        }

        SuggestionStatus.Changed -> {
            "the user opened the form and saved it with other values."
        }

        SuggestionStatus.Undone -> {
            "the user confirmed it and then took it back."
        }
    }
