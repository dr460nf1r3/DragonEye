package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private const val MAX_LINES = 6

private val queryKeyboard =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Ascii,
        imeAction = ImeAction.Go,
    )

/** The field for a query. The action of the keyboard runs it. The [sample] is visible while the field is empty. */
@Composable
public fun QueryField(
    text: TextFieldState,
    description: String,
    sample: String,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
    /** For the field without what is behind it, which is the [content]. */
    fieldModifier: Modifier = Modifier,
    /** For the text without the padding of the field. */
    textModifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    onTextLayout: (TextLayoutResult?) -> Unit = {},
    content: @Composable RowScope.() -> Unit = {},
) {
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()
    val colors = MaterialTheme.colorScheme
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
                onKeyboardAction = { onRun() },
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = MAX_LINES),
                onTextLayout = { onTextLayout(it()) },
                interactionSource = interaction,
                cursorBrush = SolidColor(colors.primary),
                decorator = { field ->
                    FieldText(sample.takeIf { text.text.isEmpty() }) { Box(textModifier) { field() } }
                },
                scrollState = scroll,
                modifier = Modifier.weight(1f).then(fieldModifier).semantics { contentDescription = description },
            )
            content()
        }
    }
}

@Composable
private fun FieldText(
    sample: String?,
    content: @Composable () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    Box(Modifier.padding(start = spacing.cardPadding, top = spacing.chipPadding, bottom = spacing.chipPadding)) {
        if (sample != null) {
            Text(text = sample, style = queryStyle(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

/** Brackets and quotes are easier to tell apart in a font where all characters have the same width. */
@Composable
@ReadOnlyComposable
internal fun queryStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
