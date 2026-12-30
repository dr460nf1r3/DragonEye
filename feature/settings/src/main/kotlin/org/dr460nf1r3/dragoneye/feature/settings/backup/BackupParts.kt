package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingPart
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.onboarding.PageButton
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
        LoadingPart(modifier.heightIn(min = ButtonDefaults.MediumContainerHeight))
    } else {
        PageButton(onClick, modifier) {
            Text(stringResource(label), style = MaterialTheme.typography.labelLargeEmphasized)
        }
    }
}

@Composable
internal fun SecondButton(
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PageButton(onClick, modifier, colors = ButtonDefaults.filledTonalButtonColors()) { Text(stringResource(label)) }
}

@Composable
@ReadOnlyComposable
internal fun UnlockResult.Refused.text(): String =
    text(refused = R.string.settings_backup_locked, failed = R.string.settings_backup_lock_failed)
