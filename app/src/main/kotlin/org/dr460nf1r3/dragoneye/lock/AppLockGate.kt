package org.dr460nf1r3.dragoneye.lock

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/**
 * Composes the [content] only while the app is open, so a locked app does not read a saved dashboard.
 * The [prompt] is a parameter because a test has no fingerprint.
 */
@Composable
internal fun AppLockGate(
    state: LockState,
    onUnlock: () -> Unit,
    prompt: @Composable ((UnlockResult) -> Unit) -> UnlockPrompt = { rememberUnlockPrompt(it) },
    content: @Composable () -> Unit,
) {
    when (state) {
        LockState.UNKNOWN -> Surface(Modifier.fillMaxSize()) {}
        LockState.LOCKED -> LockedApp(onUnlock, prompt)
        LockState.OPEN -> content()
    }
}

@Composable
private fun LockedApp(
    onUnlock: () -> Unit,
    prompt: @Composable ((UnlockResult) -> Unit) -> UnlockPrompt,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var problem: UnlockResult? by remember { mutableStateOf(null) }
    var isAsked by rememberSaveable { mutableStateOf(false) }
    val currentPrompt =
        prompt { result ->
            problem = result
            if (result is UnlockResult.Unlocked) onUnlock()
        }
    LaunchedEffect(lifecycle, currentPrompt) {
        lifecycle.withResumed {
            if (!isAsked) currentPrompt.show()
            isAsked = true
        }
    }
    LockScreen(
        problem = problem,
        onUnlock = currentPrompt::show,
        onOpenSettings = context::openSecuritySettings,
    )
}
