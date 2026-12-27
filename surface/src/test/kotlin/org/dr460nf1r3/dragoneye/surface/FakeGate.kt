package org.dr460nf1r3.dragoneye.surface

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.dr460nf1r3.dragoneye.surface.setup.SetupGate

@Stable
internal class FakeGate : SetupGate {
    var isOpen by mutableStateOf(true)

    @Composable
    override fun Guard(content: @Composable () -> Unit) {
        if (isOpen) content()
    }
}
