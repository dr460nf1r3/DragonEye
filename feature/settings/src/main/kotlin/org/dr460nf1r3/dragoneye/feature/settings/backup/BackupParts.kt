package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.button.MainButton
import org.dr460nf1r3.dragoneye.core.ui.button.mainButtonSize
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingPart
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.overview.text

/** The main button of a page. While the app works, the sign for loading is in its place, so nobody can tap again. */
@Composable
internal fun BackupButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isBusy: Boolean = false,
) {
    if (isBusy) {
        LoadingPart(modifier.mainButtonSize())
    } else {
        MainButton(stringResource(label), onClick, modifier)
    }
}

@Composable
@ReadOnlyComposable
internal fun UnlockResult.Refused.text(): String =
    text(refused = R.string.settings_backup_locked, failed = R.string.settings_backup_lock_failed)
