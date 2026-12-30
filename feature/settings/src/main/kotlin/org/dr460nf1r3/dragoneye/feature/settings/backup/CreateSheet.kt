package org.dr460nf1r3.dragoneye.feature.settings.backup

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceForm
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.ProblemText
import org.dr460nf1r3.dragoneye.feature.settings.R

/**
 * The sheet for a new backup with its picker. The picker is also there while the sheet is closed, because Android can
 * give its answer to a new process.
 */
@Composable
internal fun CreateSheet(
    page: CreatePage?,
    calls: CreateCalls,
) {
    val openPicker = rememberPlacePicker(onChoose = calls.onSave, onNoPicker = calls.onNoPicker)
    val choosePlace = {
        calls.onOpenPicker()
        openPicker(calls.fileName())
    }
    val isPickerDue = (page as? CreatePage.Ready)?.isPickerDue == true
    SideEffect(isPickerDue) { if (isPickerDue) choosePlace() }
    if (page != null) {
        ChoiceSheet(calls.onClose) { onClose ->
            CreateContent(
                page = page,
                actions = CreateActions(calls.onCreate, choosePlace, onAgain = calls.onOpen),
                onClose = onClose,
            )
        }
    }
}

@Composable
internal fun CreateContent(
    page: CreatePage,
    actions: CreateActions,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (page) {
        is CreatePage.Form -> {
            CreateForm(form = page, onCreate = actions.onCreate, onClose = onClose, modifier = modifier)
        }

        is CreatePage.Ready -> {
            ReadyPage(ready = page, onChoosePlace = actions.onChoosePlace, onClose = onClose, modifier = modifier)
        }

        is CreatePage.Done -> {
            DonePage(isEncrypted = page.isEncrypted, onClose = onClose, modifier = modifier)
        }

        is CreatePage.Lost -> {
            LostPage(page = page, onAgain = actions.onAgain, onClose = onClose, modifier = modifier)
        }
    }
}

@Composable
private fun ReadyPage(
    ready: CreatePage.Ready,
    onChoosePlace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_backup_ready),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(R.string.settings_backup_ready_hint),
    ) {
        ready.problem?.let { ProblemText(it.text) }
        BackupButton(R.string.settings_backup_place, onChoosePlace, isBusy = ready.isBusy)
    }
}

@Composable
private fun DonePage(
    isEncrypted: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_backup_done),
        onClose = onClose,
        modifier = modifier,
        explanation =
            stringResource(if (isEncrypted) R.string.settings_backup_kept else R.string.settings_backup_plain_hint),
    ) {
        BackupButton(R.string.settings_done, onClose)
    }
}

@Composable
private fun LostPage(
    page: CreatePage.Lost,
    onAgain: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceForm(
        title = stringResource(R.string.settings_backup_lost),
        onClose = onClose,
        modifier = modifier,
        explanation = stringResource(R.string.settings_backup_lost_hint),
    ) {
        if (page.isFileLeft) ProblemText(R.string.settings_backup_lost_file)
        BackupButton(R.string.settings_backup_again, onAgain)
    }
}

@get:StringRes
private val SaveProblem.text: Int
    get() =
        when (this) {
            SaveProblem.NOT_WRITTEN -> R.string.settings_backup_not_written
            SaveProblem.FILE_LEFT -> R.string.settings_backup_file_left
            SaveProblem.NO_PICKER -> R.string.settings_backup_no_picker
        }
