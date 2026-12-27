package org.dr460nf1r3.dragoneye.feature.query.console

import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.query.completion.Completion
import org.dr460nf1r3.dragoneye.feature.query.R

private val MARK = 28.dp

/** The mark of a kind has a letter and a shape, so the colour is not the only difference. */
@Immutable
internal data class KindLook(
    val label: Int,
    val letter: String,
    val container: Color,
    val content: Color,
    val shape: Shape,
)

@Composable
@ReadOnlyComposable
internal fun Completion.Kind.look(): KindLook {
    val colors = MaterialTheme.colorScheme
    val square = MaterialTheme.shapes.small
    val names = { label: Int, letter: String ->
        KindLook(
            label = label,
            letter = letter,
            container = colors.primaryContainer,
            content = colors.onPrimaryContainer,
            shape = square,
        )
    }
    val labels = { label: Int, letter: String ->
        KindLook(
            label = label,
            letter = letter,
            container = colors.tertiaryContainer,
            content = colors.onTertiaryContainer,
            shape = square,
        )
    }
    val language = { label: Int, letter: String ->
        KindLook(
            label = label,
            letter = letter,
            container = colors.secondaryContainer,
            content = colors.onSecondaryContainer,
            shape = CircleShape,
        )
    }
    return when (this) {
        Completion.Kind.HISTORY -> names(R.string.console_kind_history, "H")
        Completion.Kind.METRIC -> names(R.string.console_kind_metric, "M")
        Completion.Kind.LABEL_NAME -> labels(R.string.console_kind_label, "L")
        Completion.Kind.LABEL_VALUE -> labels(R.string.console_kind_value, "V")
        Completion.Kind.FUNCTION -> language(R.string.console_kind_function, "F")
        Completion.Kind.DURATION -> language(R.string.console_kind_duration, "D")
        Completion.Kind.KEYWORD -> language(R.string.console_kind_keyword, "K")
    }
}

/** The mark grows with its letter. TalkBack reads the [name] of the kind and not the letter. */
internal fun Modifier.kindSize(name: String): Modifier =
    sizeIn(minWidth = MARK, minHeight = MARK).clearAndSetSemantics { contentDescription = name }
