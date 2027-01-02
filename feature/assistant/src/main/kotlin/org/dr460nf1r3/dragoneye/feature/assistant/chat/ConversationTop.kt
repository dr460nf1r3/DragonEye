package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Immutable

/** What a screen has above the questions and answers of its chat. */
@Immutable
internal data class ConversationTop(
    /** How many of the first turns have no question of the user, so their questions are not on the screen. */
    val unasked: Int,
    /** The list scrolls to the [items] when this becomes true. */
    val isOpen: Boolean,
    val items: LazyListScope.() -> Unit,
)
