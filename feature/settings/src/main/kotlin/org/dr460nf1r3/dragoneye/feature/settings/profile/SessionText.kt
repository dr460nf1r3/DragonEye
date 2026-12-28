package org.dr460nf1r3.dragoneye.feature.settings.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.shownName
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.dr460nf1r3.dragoneye.feature.settings.R

internal val SessionState.severity: Severity
    get() =
        when (this) {
            is SessionState.SignedIn -> Severity.OK
            SessionState.SignedOut -> Severity.NEUTRAL
            SessionState.Unreadable -> Severity.WARNING
        }

@Composable
@ReadOnlyComposable
internal fun SessionState.description(): String =
    when (this) {
        is SessionState.SignedIn -> stringResource(R.string.settings_signed_in_as, user.shownName)
        SessionState.SignedOut -> stringResource(R.string.settings_signed_out)
        SessionState.Unreadable -> stringResource(R.string.settings_login_unreadable)
    }
