package org.dr460nf1r3.dragoneye.feature.silences.template

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.layout.AddButton
import org.dr460nf1r3.dragoneye.feature.silences.R

/** Offers the templates first. Without one it opens the empty form. */
@Composable
internal fun NewSilenceButton(
    state: TemplateListState,
    actions: TemplateListActions,
) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    AddButton(
        stringResource(R.string.silences_new),
        onClick = { if (state.templates.isEmpty()) actions.onCreate(null) else isChoosing = true },
    )
    if (isChoosing) {
        val close = {
            isChoosing = false
            actions.onForgetError()
        }
        TemplateSheet(
            state = state,
            actions =
                actions.copy(
                    onCreate = { template ->
                        close()
                        actions.onCreate(template)
                    },
                    onEdit = { template ->
                        close()
                        actions.onEdit(template)
                    },
                ),
            onDismiss = close,
        )
    }
}
