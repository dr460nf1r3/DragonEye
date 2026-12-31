package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import kotlin.math.roundToInt

// The content keeps this part of the height while the user pulls the sheet down to close it.
private const val SMALLEST_SHARE = 3

/**
 * Opens at its full height, because a choice that is only half visible is easy to miss. With [opensHalf], the user
 * still sees the screen behind it and can pull the sheet up. Its content always ends at the bottom of the window.
 *
 * The [content] is a [ChoicePage] or a [ChoiceForm], or several of them one after the other. They have the title and
 * the button that closes the sheet, which needs the function that the [content] gets.
 */
@Composable
public fun ChoiceSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    opensHalf: Boolean = false,
    content: @Composable (onClose: () -> Unit) -> Unit,
) {
    val state =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues =
                setOfNotNull(
                    SheetValue.Hidden,
                    SheetValue.PartiallyExpanded.takeIf { opensHalf },
                    SheetValue.Expanded,
                ),
        )
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() }
    }
    val handle: @Composable () -> Unit = { BottomSheetDefaults.DragHandle() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        dragHandle = handle.takeIf { opensHalf },
        modifier = modifier,
    ) {
        if (opensHalf) ExpandForKeyboard(state)
        val place =
            if (opensHalf) {
                Modifier.fillMaxHeight().aboveWindowEnd(state)
            } else {
                Modifier.padding(top = MaterialTheme.spacing.sheetMargin)
            }
        Box(place) { content(close) }
    }
}

@Composable
private fun ExpandForKeyboard(state: SheetState) {
    val isTyping = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(isTyping) { if (isTyping) state.expand() }
}

// Material moves the end of a half open sheet below the window. A field there would not be visible.
private fun Modifier.aboveWindowEnd(state: SheetState): Modifier =
    layout { measurable, constraints ->
        val full = constraints.maxHeight
        val visible = (full - state.offsetOrZero().roundToInt()).coerceAtLeast(full / SMALLEST_SHARE)
        val content = measurable.measure(constraints.copy(minHeight = visible, maxHeight = visible))
        layout(width = content.width, height = full) { content.place(x = 0, y = 0) }
    }

// The sheet has no place before its first layout.
private fun SheetState.offsetOrZero(): Float =
    try {
        requireOffset()
    } catch (_: IllegalStateException) {
        0f
    }
