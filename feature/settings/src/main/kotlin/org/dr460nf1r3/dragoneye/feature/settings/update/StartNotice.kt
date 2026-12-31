package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.address.addressOpener
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.NoticeButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.state.Notice
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeCard
import org.dr460nf1r3.dragoneye.core.update.StartCard
import org.dr460nf1r3.dragoneye.feature.settings.R
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoredCard
import org.dr460nf1r3.dragoneye.feature.settings.backup.RestoredViewModel
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

/** The card for the start screen, or null if the user has nothing to answer and nothing to read. */
@Composable
fun startNotice(
    viewModel: UpdateViewModel = hiltViewModel(),
    restored: RestoredViewModel = hiltViewModel(),
): Notice? {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profiles by restored.profiles.collectAsStateWithLifecycle()
    profiles?.let { return Notice { RestoredCard(profiles = it, onClose = restored::close) } }
    return when (state?.card) {
        StartCard.QUESTION -> {
            Notice { QuestionCard(onChoose = viewModel::choose) }
        }

        StartCard.UPDATED -> {
            val watchFile = state?.ownWatchFile
            Notice { UpdatedCard(viewModel.ownChanges, onClose = viewModel::keepSeen, watchFile = watchFile) }
        }

        null -> {
            null
        }
    }
}

@Composable
internal fun QuestionCard(
    onChoose: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    NoticeCard(
        severity = Severity.NEUTRAL,
        title = stringResource(R.string.settings_updates_question),
        explanation = stringResource(R.string.settings_updates_explanation),
        modifier = modifier,
    ) {
        ChipRow(Modifier.fillMaxWidth()) {
            NoticeButton(stringResource(R.string.settings_updates_turn_on), onClick = { onChoose(true) })
            NoticeButton(stringResource(Icons.string.ui_not_now), onClick = { onChoose(false) })
        }
    }
}

/** The card goes away with the sheet, because the user has then seen the changes. */
@Composable
internal fun UpdatedCard(
    changes: Changes,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    watchFile: String? = null,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    NoticeCard(
        severity = Severity.OK,
        title = stringResource(R.string.settings_updated, changes.version),
        explanation = stringResource(R.string.settings_updated_hint).withWatch(watchFile),
        modifier = modifier,
    ) {
        ChipRow(Modifier.fillMaxWidth()) {
            FirstButton(stringResource(R.string.settings_updates_news), onClick = { isOpen = true })
            NoticeButton(stringResource(R.string.settings_updated_close), onClose)
        }
    }
    if (isOpen) ChangesSheet(changes = changes, onDismiss = onClose, onOpenPage = addressOpener()::open)
}
