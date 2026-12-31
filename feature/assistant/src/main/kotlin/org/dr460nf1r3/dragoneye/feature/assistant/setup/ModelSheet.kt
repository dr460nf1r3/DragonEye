package org.dr460nf1r3.dragoneye.feature.assistant.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.ui.choice.RadioRow
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoicePage
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.AwaitedContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R
import org.dr460nf1r3.dragoneye.feature.assistant.failure.FailureCard

/** The models of the server. The [list] is null while it loads. A server without one still takes a typed name. */
@Composable
internal fun ModelSheet(
    list: ModelList?,
    chosen: String,
    onChoose: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ChoiceSheet(onDismiss = onDismiss, modifier = modifier) { onClose ->
        ChoicePage(title = stringResource(R.string.assistant_model), onClose = onClose) {
            AwaitedContent(isLoading = list == null) {
                when (list) {
                    is ModelList.Known -> {
                        Models(names = StableList(list.names), chosen = chosen, onChoose = onChoose)
                    }

                    is ModelList.Failed -> {
                        NoModels { FailureCard(list.failure) }
                    }

                    null -> {}
                }
            }
        }
    }
}

@Composable
private fun Models(
    names: StableList<String>,
    chosen: String,
    onChoose: (String) -> Unit,
) {
    if (names.isEmpty()) {
        NoModels()
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            itemsIndexed(names) { index, name ->
                RadioRow(
                    name = name,
                    isChosen = name == chosen,
                    onChoose = { onChoose(name) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = names.size),
                )
            }
        }
    }
}

@Composable
private fun NoModels(content: @Composable () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap)) {
        content()
        Text(stringResource(R.string.assistant_no_models))
    }
}

@PreviewLightDark
@Composable
private fun ModelSheetPreview() {
    DragonEyeTheme(isMotionRemoved = false) {
        ModelSheet(
            list = ModelList.Known(listOf("claude-haiku", "claude-opus")),
            chosen = "claude-opus",
            onChoose = {},
            onDismiss = {},
        )
    }
}
