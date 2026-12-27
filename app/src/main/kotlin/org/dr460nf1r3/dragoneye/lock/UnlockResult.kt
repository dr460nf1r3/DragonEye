package org.dr460nf1r3.dragoneye.lock

import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricPrompt
import org.dr460nf1r3.dragoneye.core.model.UnlockResult

private val DISMISSALS =
    setOf(BiometricPrompt.ERROR_CANCELED, BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON)

internal fun AuthenticationResult.toUnlockResult(): UnlockResult =
    when (this) {
        is AuthenticationResult.Success -> {
            UnlockResult.Unlocked
        }

        is AuthenticationResult.Error -> {
            when (errorCode) {
                in DISMISSALS -> UnlockResult.Dismissed
                BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> UnlockResult.NoScreenLock
                else -> UnlockResult.Failed(errString.toString())
            }
        }

        is AuthenticationResult.CustomFallbackSelected -> {
            UnlockResult.Dismissed
        }
    }
