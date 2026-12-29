package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * Opens at its full height, because a choice that is only half visible is easy to miss.
 *
 * The [content] is a [ChoicePage] or a [ChoiceForm], or several of them one after the other. They have the title and
 * the button that closes the sheet, which needs the function that the [content] gets.
 */
@Composable
public fun ChoiceSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (onClose: () -> Unit) -> Unit,
) {
    val state =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, dragHandle = null, modifier = modifier) {
        Box(Modifier.padding(top = MaterialTheme.spacing.sheetMargin)) { content(close) }
    }
}
