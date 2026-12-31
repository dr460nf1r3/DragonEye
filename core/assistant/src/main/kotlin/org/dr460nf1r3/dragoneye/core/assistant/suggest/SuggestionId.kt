package org.dr460nf1r3.dragoneye.core.assistant.suggest

import kotlinx.serialization.Serializable

/** The number of a suggestion in its chat, which the model also uses for it. */
@JvmInline
@Serializable
public value class SuggestionId(
    public val value: Int,
)
