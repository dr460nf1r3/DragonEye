package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.permission.LocalNetworkButton

/**
 * The one button that can solve an [error]: sign in, give the permission for the local network, or try again.
 * [onRetry] is also called when the user gave the permission.
 */
@Composable
public fun ErrorAction(
    error: StackError,
    onRetry: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (error == StackError.LocalNetworkBlocked) {
        LocalNetworkButton(onGrant = onRetry, modifier = modifier)
    } else if (error == StackError.SignedOut) {
        FirstButton(stringResource(R.string.ui_sign_in), onSignIn, modifier)
    } else {
        FirstButton(stringResource(R.string.ui_retry), onRetry, modifier)
    }
}
