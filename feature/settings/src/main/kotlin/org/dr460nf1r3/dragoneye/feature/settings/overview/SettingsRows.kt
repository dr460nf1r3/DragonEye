package org.dr460nf1r3.dragoneye.feature.settings.overview

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.status.StatusMark
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.profile.description
import org.dr460nf1r3.dragoneye.feature.settings.profile.severity

@Composable
internal fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

/** The rows of a list stand out from the screen, so their segments are visible. */
@Composable
internal fun rowColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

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
internal fun AppLockRow(
    option: AppLockOption,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAvailable = option != AppLockOption.UNAVAILABLE
    val hint = if (isAvailable) R.string.settings_app_lock_hint else R.string.settings_app_lock_unavailable
    SegmentedListItem(
        checked = option == AppLockOption.ON,
        onCheckedChange = onChange,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = rowColors(),
        enabled = isAvailable,
        leadingContent = { Icon(painterResource(R.drawable.settings_lock), contentDescription = null) },
        supportingContent = { Text(stringResource(hint)) },
        trailingContent = {
            Switch(checked = option == AppLockOption.ON, onCheckedChange = null, enabled = isAvailable)
        },
        modifier = modifier,
    ) {
        Text(stringResource(R.string.settings_app_lock))
    }
}
