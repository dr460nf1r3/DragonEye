package org.dr460nf1r3.dragoneye.wear.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import javax.inject.Inject

private const val KEEP_FOR_ROTATION = 5_000L

@HiltViewModel
internal class ProofViewModel
    @Inject
    constructor(
        private val phone: PhoneLink,
    ) : ViewModel() {
        private val question = MutableStateFlow<Question>(Question.Open)

        val state: StateFlow<ProofState> =
            combine(phone.proof, question, ::ProofState)
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(KEEP_FOR_ROTATION), ProofState())

        fun ask() {
            if (question.value == Question.Asked) return
            question.value = Question.Asked
            viewModelScope.launch { question.value = Question.Answered(phone.ask()) }
        }
    }
