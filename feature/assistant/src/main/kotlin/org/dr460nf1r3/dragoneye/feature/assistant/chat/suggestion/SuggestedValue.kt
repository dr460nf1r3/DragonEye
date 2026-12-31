package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.ui.label.Pill
import org.dr460nf1r3.dragoneye.core.ui.label.PillText
import org.dr460nf1r3.dragoneye.core.ui.layout.ChipRow
import org.dr460nf1r3.dragoneye.core.ui.layout.Fact
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.R

/** One value of a suggestion. The user confirms each of them, so none is left out. */
@Immutable
internal data class SuggestedValue(
    val name: String,
    val text: String = "",
    val matchers: List<LabelMatcher> = emptyList(),
    /** The value that the stack has now. Null if it stays the same or if there is none. */
    val before: String? = null,
)

@Composable
@ReadOnlyComposable
internal fun value(
    @StringRes name: Int,
    text: String,
): SuggestedValue = SuggestedValue(name = stringResource(name), text = text)

@Composable
internal fun ValueLine(
    value: SuggestedValue,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.lineGap), modifier = modifier) {
        if (value.matchers.isEmpty()) {
            Fact(name = value.name, value = value.text)
        } else {
            Text(
                text = value.name,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
            ChipRow { value.matchers.forEach { Pill(it.visiblePill()) } }
        }
        value.before?.let { before ->
            Text(
                text = stringResource(R.string.assistant_chat_before, before),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// A backslash belongs to a regular expression, so it stays as it is there.
private fun LabelMatcher.visiblePill(): PillText {
    val isRegex = operation == LabelMatcher.Operation.MATCHES || operation == LabelMatcher.Operation.NOT_MATCHES
    val shown = if (isRegex && value.isNotBlank() && value == value.trim()) wholeQuery(value) else wholeName(value)
    return PillText(value = shown, name = "${wholeName(name)} ${operation.symbol} ")
}

internal fun List<LabelMatcher>.line(): String = joinToString("\n") { it.visiblePill().run { name + value } }
