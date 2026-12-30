package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.choice.InfoRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.core.ui.time.timeText
import org.dr460nf1r3.dragoneye.feature.settings.R

/** What is in the file, and what goes with a restore. Nothing has changed yet. */
@Composable
internal fun RestoreSummary(
    summary: RestorePage.Summary,
    onRestore: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backup = summary.backup
    ChoiceForm(
        title = stringResource(R.string.settings_restore),
        onClose = onClose,
        modifier = modifier,
        explanation =
            stringResource(R.string.settings_restore_from, timeText().date(backup.createdAt), backup.appVersion),
    ) {
        if (backup.profiles.isEmpty()) {
            Text(stringResource(R.string.settings_restore_no_profile))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                backup.profiles.forEachIndexed { index, profile ->
                    InfoRow(
                        name = profile.name,
                        hint =
                            stringResource(
                                if (profile.hasLogin) {
                                    R.string.settings_restore_login
                                } else {
                                    R.string.settings_restore_no_login
                                },
                            ),
                        shapes = ListItemDefaults.segmentedShapes(index = index, count = backup.profiles.size),
                    )
                }
            }
        }
        NoticeCard(
            severity = Severity.WARNING,
            title = stringResource(R.string.settings_restore_warning),
            explanation = replacedText(summary.ownProfiles),
        )
        summary.refusal?.let { ProblemText(it.text()) }
        BackupButton(R.string.settings_restore_confirm, onRestore, isBusy = summary.isBusy)
    }
}

@Composable
@ReadOnlyComposable
private fun replacedText(profiles: Int): String =
    if (profiles == 0) {
        stringResource(R.string.settings_restore_replaces_settings)
    } else {
        pluralStringResource(id = R.plurals.settings_restore_replaces, count = profiles, profiles)
    }
