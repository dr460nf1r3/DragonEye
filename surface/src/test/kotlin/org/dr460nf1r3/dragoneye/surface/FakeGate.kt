package org.dr460nf1r3.dragoneye.surface

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.dr460nf1r3.dragoneye.surface.setup.SetupGate

@Stable
internal class FakeGate : SetupGate {
    var isOpen by mutableStateOf(true)

    /** The colour of the theme around the content. */
    var primary = Color.Unspecified
        private set

    @Composable
    override fun Guard(content: @Composable () -> Unit) {
        val shown = MaterialTheme.colorScheme.primary
        SideEffect { primary = shown }
        if (isOpen) content()
    }
}
