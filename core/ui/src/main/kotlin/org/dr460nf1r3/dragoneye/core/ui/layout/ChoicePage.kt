package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.dr460nf1r3.dragoneye.core.ui.input.InputBackground
import org.dr460nf1r3.dragoneye.core.ui.input.InputsOn
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * A page of a [ChoiceSheet] whose [content] scrolls by itself. The title and the button that closes the sheet stay
 * above it. The [onClose] is the function that the sheet gives, and null for a page in a pane. The [mark] is before
 * the title, and the [action] is a text button before the one that closes the sheet.
 */
@Composable
public fun ChoicePage(
    title: String,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    mark: (@Composable () -> Unit)? = null,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    PageFrame(isInSheet = onClose != null, modifier.padding(bottom = MaterialTheme.spacing.sheetMargin)) {
        SheetHeader(title = title, onClose = onClose, explanation = explanation, mark = mark, action = action)
        content()
    }
}

/** A simple [ChoicePage] for a [content] with a small limit, which scrolls as a whole. */
@Composable
public fun ChoiceForm(
    title: String,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    explanation: String? = null,
    gap: Dp = MaterialTheme.spacing.partGap,
    content: @Composable ColumnScope.() -> Unit,
) {
    PageFrame(isInSheet = onClose != null, modifier) {
        SheetHeader(title = title, onClose = onClose, explanation = explanation)
        Column(
            verticalArrangement = Arrangement.spacedBy(gap),
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = MaterialTheme.spacing.sheetMargin),
            content = content,
        )
    }
}

@Composable
private fun PageFrame(
    isInSheet: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    VisibleSizes {
        InputsOn(if (isInSheet) InputBackground.RAISED else InputBackground.SCREEN) {
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.partGap),
                modifier = modifier.fillMaxWidth().imePadding().padding(horizontal = MaterialTheme.spacing.sheetMargin),
                content = content,
            )
        }
    }
}
