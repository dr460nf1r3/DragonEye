package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.layout.iconAtEnd
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.query.R
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val MAX_LINES = 6

private val queryKeyboard =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Ascii,
        imeAction = ImeAction.Go,
    )

/** The field for the query. The action of the keyboard runs it. */
@Composable
internal fun QueryEditor(
    text: TextFieldState,
    place: CursorPlace,
    choice: SuggestionChoice,
    isListOpen: Boolean,
    actions: ConsoleActions,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.console_editor)
    Surface(
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(2.dp, if (isFocused) colors.primary else Color.Transparent),
        modifier = modifier,
    ) {
        Row(Modifier.fillMaxWidth().padding(end = MaterialTheme.spacing.cardPadding)) {
            BasicTextField(
                state = text,
                inputTransformation = bracketPairs,
                textStyle = queryStyle().copy(color = colors.onSurface),
                keyboardOptions = queryKeyboard,
                onKeyboardAction = { actions.onRun() },
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = MAX_LINES),
                onTextLayout = { place.layout = it() },
                interactionSource = interaction,
                cursorBrush = SolidColor(colors.primary),
                decorator = { field -> EditorText(isEmpty = text.text.isEmpty(), place = place, content = field) },
                scrollState = place.scroll,
                modifier =
                    Modifier
                        .weight(1f)
                        .onPreviewKeyEvent { choice.handle(it, actions) }
                        .semantics { contentDescription = description },
            )
            ListButton(isListOpen, actions)
        }
    }
}

@Composable
private fun EditorText(
    isEmpty: Boolean,
    place: CursorPlace,
    content: @Composable () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Box(Modifier.padding(start = spacing.cardPadding, top = spacing.chipPadding, bottom = spacing.chipPadding)) {
        if (isEmpty) {
            Text(
                text = stringResource(R.string.console_editor_sample),
                style = queryStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(with(place) { Modifier.cursorText() }) { content() }
    }
}

@Composable
private fun ListButton(
    isListOpen: Boolean,
    actions: ConsoleActions,
) {
    val icon = if (isListOpen) Icons.drawable.ui_collapse else Icons.drawable.ui_expand
    val label = if (isListOpen) R.string.console_hide_suggestions else R.string.console_show_suggestions
    IconButton(
        onClick = if (isListOpen) actions.onCloseSuggestions else actions.onSuggest,
        modifier = Modifier.iconAtEnd(),
    ) {
        Icon(painterResource(icon), stringResource(label))
    }
}

/** Brackets and quotes are easier to tell apart in a font where all characters have the same width. */
@Composable
@ReadOnlyComposable
internal fun queryStyle() = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
