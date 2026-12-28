package org.dr460nf1r3.dragoneye.feature.alerts.feed

import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Counts the writes of the app, so the list and the detail next to it both load the new state at once. */
@ActivityRetainedScoped
internal class SilenceChanges
    @Inject
    constructor() {
        private val writes = MutableStateFlow(0)

        val count: StateFlow<Int> = writes.asStateFlow()

        fun add() {
            writes.update { it + 1 }
        }
    }
