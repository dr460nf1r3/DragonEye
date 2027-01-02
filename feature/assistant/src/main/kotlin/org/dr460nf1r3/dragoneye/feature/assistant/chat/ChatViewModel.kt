package org.dr460nf1r3.dragoneye.feature.assistant.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The chat of one owner of a profile. An answer goes on while the chat is not on the screen. */
@HiltViewModel
internal class ChatViewModel
    @Inject
    constructor(
        parts: ChatParts,
        saved: SavedStateHandle,
    ) : ViewModel() {
        val session = ChatSession(parts, viewModelScope)

        init {
            viewModelScope.launch {
                session.opened.restore(saved)
                session.opened.remember(saved)
            }
        }
    }
