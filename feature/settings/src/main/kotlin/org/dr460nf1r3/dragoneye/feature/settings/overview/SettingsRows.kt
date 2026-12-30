package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.profile.description
import org.dr460nf1r3.dragoneye.feature.settings.profile.severity
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

@Composable
internal fun ProfileRow(
    profile: ProfileSummary,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListRow(
        isChosen = profile.isActive,
        onChoose = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        leadingContent = { StatusMark(profile.session.severity, contentDescription = null) },
        overlineContent =
            if (profile.isActive) {
                { Text(stringResource(R.string.settings_active)) }
            } else {
                null
            },
        supportingContent = { Text(profile.session.description()) },
        modifier = modifier,
    ) {
        Text(profile.name)
    }
}

@Composable
internal fun NotificationsRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListRow(
        onClick = onClick,
        leadingContent = { Icon(painterResource(Icons.drawable.ui_alert), contentDescription = null) },
        supportingContent = { Text(stringResource(R.string.settings_alerts_hint)) },
        modifier = modifier,
    ) {
        Text(stringResource(R.string.settings_alerts))
    }
}

@Composable
internal fun AppLockRow(
    option: AppLockOption,
    refusal: UnlockResult.Refused?,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAvailable = option != AppLockOption.UNAVAILABLE
    SwitchRow(
        name = stringResource(R.string.settings_app_lock),
        hint = option.hint(refusal),
        isOn = option == AppLockOption.ON,
        onChange = onChange,
        modifier = modifier,
        isEnabled = isAvailable,
        icon = painterResource(Icons.drawable.ui_lock),
    )
}

@Composable
@ReadOnlyComposable
private fun AppLockOption.hint(refusal: UnlockResult.Refused?): String =
    when {
        this == AppLockOption.UNAVAILABLE -> {
            stringResource(R.string.settings_app_lock_unavailable)
        }

        refusal != null -> {
            refusal.text(refused = R.string.settings_app_lock_refused, failed = R.string.settings_app_lock_failed)
        }

        else -> {
            stringResource(R.string.settings_app_lock_hint)
        }
    }

/** Why the app did not go on without an unlock. The text of [failed] has a place for the reason of Android. */
@Composable
@ReadOnlyComposable
internal fun UnlockResult.Refused.text(
    @StringRes refused: Int,
    @StringRes failed: Int,
): String =
    when (this) {
        UnlockResult.NoScreenLock -> stringResource(R.string.settings_app_lock_unavailable)
        is UnlockResult.Failed -> stringResource(failed, message)
        UnlockResult.Dismissed, UnlockResult.NoPrompt -> stringResource(refused)
    }
