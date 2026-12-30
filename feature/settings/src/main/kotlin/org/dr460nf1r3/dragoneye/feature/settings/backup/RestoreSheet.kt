package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingPart
import org.dr460nf1r3.dragoneye.feature.settings.R

@Composable
internal fun RestoreSheet(
    page: RestorePage,
    actions: RestoreActions,
    onDismiss: () -> Unit,
) {
    ChoiceSheet(onDismiss) { onClose -> RestoreContent(page = page, actions = actions, onClose = onClose) }
}

@Composable
internal fun RestoreContent(
    page: RestorePage,
    actions: RestoreActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (page) {
        RestorePage.Reading -> {
            LoadingPage(stringResource(R.string.settings_restore_reading), onClose, modifier)
        }

        is RestorePage.Password -> {
            RestorePasswordForm(page = page, onDecrypt = actions.onDecrypt, onClose = onClose, modifier = modifier)
        }

        is RestorePage.Unusable -> {
            UnusablePage(
                problem = page.problem,
                onChooseFile = actions.onChooseFile,
                onClose = onClose,
                modifier = modifier,
            )
        }

        is RestorePage.Summary -> {
            RestoreSummary(summary = page, onRestore = actions.onRestore, onClose = onClose, modifier = modifier)
        }

        RestorePage.Restoring -> {
            LoadingPage(stringResource(R.string.settings_restore_running), onClose, modifier)
        }

        RestorePage.Failed -> {
            EndPage(
                title = stringResource(R.string.settings_restore_failed),
                explanation = stringResource(R.string.settings_restore_failed_hint),
                onClose = onClose,
                modifier = modifier,
            )
        }

        is RestorePage.Done -> {
            EndPage(
                title = stringResource(R.string.settings_restored),
                explanation = restoredText(page.profiles),
                onClose = onClose,
                modifier = modifier,
            )
        }
    }
}

@Composable
@ReadOnlyComposable
internal fun restoredText(profiles: Int): String =
    if (profiles == 0) {
        stringResource(R.string.settings_restored_empty)
    } else {
        pluralStringResource(id = R.plurals.settings_restored_hint, count = profiles, profiles)
    }

@Composable
private fun LoadingPage(
    explanation: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_restore),
        onClose = onClose,
        modifier = modifier,
        explanation = explanation,
    ) { LoadingPart() }
}

@Composable
private fun UnusablePage(
    problem: FileProblem,
    onChooseFile: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (title, explanation) =
        when (problem) {
            FileProblem.NO_BACKUP -> R.string.settings_restore_unreadable to R.string.settings_restore_unreadable_hint
            FileProblem.TOO_NEW -> R.string.settings_restore_new to R.string.settings_restore_new_hint
            FileProblem.NOT_READ -> R.string.settings_restore_not_read to R.string.settings_restore_not_read_hint
            FileProblem.NO_PICKER -> R.string.settings_restore_no_picker to R.string.settings_backup_no_picker
        }
    ChoiceForm(
        title = stringResource(title),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(explanation),
    ) { BackupButton(R.string.settings_restore_another, onChooseFile) }
}

@Composable
private fun EndPage(
    title: String,
    explanation: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(title = title, onClose = onClose, modifier = modifier, explanation = explanation) {
        BackupButton(R.string.settings_done, onClose)
    }
}
