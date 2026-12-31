package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.alerts.template.without
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.current
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import javax.inject.Inject

/** The templates of the active profile. They do not need the server, so they are apart from the silences. */
@HiltViewModel
internal class TemplateListViewModel
    @Inject
    constructor(
        private val own: OwnProfile,
        private val store: SilenceTemplateStore,
    ) : ViewModel() {
        private val error = MutableStateFlow<StackError?>(null)

        val state: StateFlow<TemplateListState> =
            own.profile
                .flatMapLatest { profile -> profile?.let { store.templates(it.id) } ?: flowOf(emptyList()) }
                .combine(error, ::TemplateListState)
                .stateIn(viewModelScope, KEEP_FOR_ROTATION, TemplateListState())

        fun delete(template: SilenceTemplate) {
            error.value = null
            viewModelScope.launch {
                val answer = own.current()?.let { profile -> store.update(profile.id) { it.without(template.name) } }
                error.value = (answer as? Outcome.Failure)?.error
            }
        }

        fun forgetError() {
            error.value = null
        }
    }
