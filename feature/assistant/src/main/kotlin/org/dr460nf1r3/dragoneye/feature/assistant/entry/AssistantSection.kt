package org.dr460nf1r3.dragoneye.feature.assistant.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.dr460nf1r3.dragoneye.core.ui.choice.ListRow
import org.dr460nf1r3.dragoneye.core.ui.layout.SectionHeading
import org.dr460nf1r3.dragoneye.core.ui.layout.headingItem
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** The assistant of the active profile as a section of the settings overview. Without a profile it is empty. */
@Composable
fun AssistantSection(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AssistantSection(onOpen = onOpen, modifier = modifier, viewModel = hiltViewModel())
}

@Composable
private fun AssistantSection(
    onOpen: () -> Unit,
    viewModel: AssistantEntryViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let { AssistantSection(entry = it, onOpen = onOpen, modifier = modifier) }
}

@Composable
internal fun AssistantSection(
    entry: AssistantEntry,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = entry.model
    Column(modifier) {
        SectionHeading(stringResource(Common.string.ui_assistant), Modifier.headingItem(isFirst = false))
        ListRow(
            onClick = onOpen,
            leadingContent = { Icon(painterResource(Common.drawable.ui_eye), contentDescription = null) },
            supportingContent = {
                Text(
                    if (model == null) {
                        stringResource(R.string.assistant_off)
                    } else {
                        stringResource(R.string.assistant_two_parts, model.model, model.server)
                    },
                )
            },
        ) { Text(stringResource(R.string.assistant_for, entry.profile)) }
    }
}
