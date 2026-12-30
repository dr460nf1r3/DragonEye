package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import org.dr460nf1r3.dragoneye.feature.settings.login.clearSecret

/** The two fields for the password of a new backup. */
internal class Passwords {
    val first = TextFieldState()
    val repeated = TextFieldState()

    fun problem(): PasswordProblem? =
        when {
            first.text.isEmpty() -> PasswordProblem.EMPTY
            !first.text.contentEquals(repeated.text) -> PasswordProblem.DIFFERENT
            else -> null
        }

    fun clear() {
        first.clearSecret()
        repeated.clearSecret()
    }
}

/** Not saveable, so Android never writes a password to the saved state. The end of the form also empties the fields. */
@Composable
internal fun rememberPasswords(): Passwords {
    val passwords = remember { Passwords() }
    DisposableEffect(passwords) { onDispose(passwords::clear) }
    return passwords
}
