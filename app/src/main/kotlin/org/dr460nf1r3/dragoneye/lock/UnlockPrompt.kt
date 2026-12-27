package org.dr460nf1r3.dragoneye.lock

import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.R
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

/** Shows the prompt of Android for the fingerprint, the face or the screen lock. */
fun interface UnlockPrompt {
    fun show()
}

@Composable
internal fun rememberUnlockPrompt(onResult: (UnlockResult) -> Unit): UnlockPrompt {
    val title = stringResource(R.string.app_unlock)
    val launcher = rememberAuthenticationLauncher { onResult(it.toUnlockResult()) }
    return remember(launcher, title) {
        UnlockPrompt {
            launcher.launch(
                biometricRequest(title, Biometric.Fallback.DeviceCredential) {
                    setMinStrength(Biometric.Strength.Class2)
                },
            )
        }
    }
}
