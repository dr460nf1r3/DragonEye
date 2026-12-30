package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.feature.settings.R

/** The app closed the sheet of the restore with all other screens, so the start screen says how it ended. */
@Composable
internal fun RestoredCard(
    profiles: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NoticeCard(
        severity = Severity.OK,
        title = stringResource(R.string.settings_restored),
        explanation = restoredText(profiles),
        modifier = modifier,
    ) { NoticeButton(stringResource(R.string.settings_updated_close), onClose) }
}
