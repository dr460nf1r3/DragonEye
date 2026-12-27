package org.dr460nf1r3.dragoneye.core.device.unlock

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/**
 * Connects a request with the prompt of the screen, because only an activity can show the prompt of Android. A request
 * without an attached prompt is refused.
 */
public class PromptedUnlock : DeviceUnlock {
    private val turn = Mutex()
    private val prompt = MutableStateFlow<(() -> Unit)?>(null)
    private val open = MutableStateFlow<CompletableDeferred<UnlockResult>?>(null)

    override suspend fun request(): UnlockResult =
        turn.withLock {
            val show = prompt.value ?: return UnlockResult.NoPrompt
            val result = CompletableDeferred<UnlockResult>()
            open.value = result
            try {
                show()
                result.await()
            } finally {
                open.value = null
            }
        }

    /** Call this while the unlocked app is on the screen. [show] opens the prompt, and [answer] takes its result. */
    public fun attach(show: () -> Unit) {
        prompt.value = show
    }

    /** Call this when the screen goes away. A prompt that is open has no answer then, so its request is refused. */
    public fun detach() {
        prompt.value = null
        answer(UnlockResult.Dismissed)
    }

    public fun answer(result: UnlockResult) {
        open.value?.complete(result)
    }
}
