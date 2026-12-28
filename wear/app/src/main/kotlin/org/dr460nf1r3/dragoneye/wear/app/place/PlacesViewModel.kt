package org.dr460nf1r3.dragoneye.wear.app.place

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** The open screens. They survive a change of the language, but not the end of the process, so no file has them. */
@HiltViewModel
internal class PlacesViewModel
    @Inject
    constructor() : ViewModel() {
        private val stack = MutableStateFlow<List<WatchPlace>>(listOf(WatchPlace.Alerts))
        val places: StateFlow<List<WatchPlace>> = stack.asStateFlow()

        fun open(place: WatchPlace) {
            stack.update { if (it.last() == place) it else it + place }
        }

        /** Does nothing for a screen that is not on top, because a back gesture can arrive two times. */
        fun leave(place: WatchPlace) {
            stack.update { if (it.size > 1 && it.last() == place) it.dropLast(1) else it }
        }
    }
