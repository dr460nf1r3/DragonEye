package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** A card in the chat. The app writes nothing before the user confirms it. */
@Serializable
public data class Suggestion(
    val id: SuggestionId,
    val action: SuggestedAction,
    /** The last time at which the app read what the action is about, with the count of the alerts. */
    @Serializable(InstantSerializer::class)
    val checkedAt: Instant,
    /** The alerts that the silence matches, as the app counted them. Null for an action without a silence. */
    val alerts: Int? = null,
    val status: SuggestionStatus = SuggestionStatus.Open(),
    /** The last result that the model knows. */
    val told: String? = null,
)

/** False if the app must check the suggestion again before the user can confirm it. */
public fun Suggestion.isFresh(now: Instant): Boolean = now < checkedAt + AssistantLimits.SUGGESTION_LIFE
