package org.dr460nf1r3.dragoneye.shell

import androidx.lifecycle.ViewModel

/** Knows that the navigation deleted it. */
internal class ScreenModel : ViewModel() {
    var isCleared = false

    override fun onCleared() {
        isCleared = true
    }
}
