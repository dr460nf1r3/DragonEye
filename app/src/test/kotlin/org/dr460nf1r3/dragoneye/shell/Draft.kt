package org.dr460nf1r3.dragoneye.shell

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel

/** What a user typed, in the view model of a screen. */
internal class Draft : ViewModel() {
    val text = TextFieldState()
}
