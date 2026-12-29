package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientModeManager
import kotlinx.coroutines.channels.Channel

/** The display that Wear OS dims when nobody uses the watch. It then wakes the app about one time in a minute. */
internal class FakeAmbient : AmbientModeManager {
    private val ticks = Channel<Unit>(Channel.CONFLATED)

    override var currentAmbientMode: AmbientMode by mutableStateOf(AmbientMode.Interactive)
        private set

    override suspend fun withAmbientTick(block: () -> Unit) {
        ticks.receive()
        block()
    }

    fun dim() {
        currentAmbientMode = AmbientMode.Ambient(isBurnInProtectionRequired = true, isLowBitAmbientSupported = true)
    }

    fun wake() {
        currentAmbientMode = AmbientMode.Interactive
    }

    fun tick() {
        ticks.trySend(Unit)
    }
}
