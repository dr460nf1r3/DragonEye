package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.assistant.suggest.isFresh
import org.dr460nf1r3.dragoneye.core.ui.button.FirstButton
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ContentCard
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.core.ui.time.currentMinute
import org.dr460nf1r3.dragoneye.feature.assistant.R
import kotlin.time.Duration.Companion.seconds
import org.dr460nf1r3.dragoneye.core.ui.R as Common

private val TIME_TO_READ = 1.seconds

/** Nothing of the suggestion happens before a tap on its filled button. */
@Composable
internal fun SuggestionCard(
    suggestion: Suggestion,
    actions: SuggestionActions,
    modifier: Modifier = Modifier,
) {
    val status = suggestion.status
    ContentCard(modifier) {
        Title(suggestion, onDismiss = { actions.onDismiss(suggestion.id) })
        if (status !is SuggestionStatus.Dismissed && status !is SuggestionStatus.Changed) {
            suggestion.action.values().forEach { ValueLine(it) }
            suggestion.alerts?.let {
                Fact(name = stringResource(R.string.assistant_chat_value_matching), value = "$it")
            }
        }
        SuggestionResult(suggestion, actions)
        if (status.isWaiting) Buttons(suggestion, actions)
    }
}

private val SuggestionStatus.isWaiting: Boolean
    get() = this is SuggestionStatus.Open || this is SuggestionStatus.NeedsConfirmation

@Composable
private fun Title(
    suggestion: Suggestion,
    onDismiss: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap)) {
        Text(
            text = stringResource(suggestion.action.title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            modifier = Modifier.weight(1f).align(Alignment.CenterVertically).semantics { heading() },
        )
        if (suggestion.status.isWaiting) {
            IconButton(onDismiss) {
                Icon(painterResource(Common.drawable.ui_clear), stringResource(R.string.assistant_chat_dismiss))
            }
        }
    }
}

@Composable
private fun Buttons(
    suggestion: Suggestion,
    actions: SuggestionActions,
) {
    val isOpen = suggestion.status is SuggestionStatus.Open
    ChipRow {
        if (suggestion.isFresh(currentMinute())) {
            FirstButton(
                text = stringResource(suggestion.action.verb),
                onClick = { actions.onConfirm(suggestion.id) },
                isEnabled = isOpen && hasTimeToRead(suggestion),
            )
        } else {
            FirstButton(
                text = stringResource(R.string.assistant_chat_check_again),
                onClick = { actions.onCheck(suggestion.id) },
                isEnabled = isOpen,
            )
        }
        if (suggestion.action.hasForm) {
            SecondButton(
                text = stringResource(R.string.assistant_chat_change),
                onClick = { actions.onChange(suggestion) },
                isEnabled = isOpen,
            )
        }
    }
}

// False for a moment after a check, because a double tap on its button must not reach the one that writes.
@Composable
private fun hasTimeToRead(suggestion: Suggestion): Boolean {
    val isRenewed = (suggestion.status as? SuggestionStatus.Open)?.isRenewed == true
    var isReady by remember(suggestion.checkedAt, isRenewed) { mutableStateOf(!isRenewed) }
    LaunchedEffect(suggestion.checkedAt, isRenewed) {
        delay(TIME_TO_READ)
        isReady = true
    }
    return isReady
}
