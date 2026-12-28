package org.dr460nf1r3.dragoneye.lock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import org.dr460nf1r3.dragoneye.core.device.unlock.PromptedUnlock
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/**
 * Lets the features ask for an unlock while this is in the composition, which is only inside of the [AppLockGate]. The
 * [prompt] is a parameter because a test has no fingerprint.
 */
@Composable
internal fun UnlockPromptHost(
    unlock: PromptedUnlock,
    prompt: @Composable ((UnlockResult) -> Unit) -> UnlockPrompt = { rememberUnlockPrompt(it) },
) {
    val current = prompt(unlock::answer)
    DisposableEffect(unlock, current) {
        unlock.attach(current::show)
        onDispose(unlock::detach)
    }
}
