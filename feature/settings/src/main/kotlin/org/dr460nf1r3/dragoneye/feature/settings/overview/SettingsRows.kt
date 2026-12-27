package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.choice.SwitchRow
import org.dr460nf1r3.dragoneye.core.ui.choice.rowColors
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
    SegmentedListItem(
        selected = profile.isActive,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = rowColors(),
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
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = rowColors(),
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
        this == AppLockOption.UNAVAILABLE || refusal is UnlockResult.NoScreenLock -> {
            stringResource(R.string.settings_app_lock_unavailable)
        }

        refusal is UnlockResult.Failed -> {
            stringResource(R.string.settings_app_lock_failed, refusal.message)
        }

        refusal != null -> {
            stringResource(R.string.settings_app_lock_refused)
        }

        else -> {
            stringResource(R.string.settings_app_lock_hint)
        }
    }
