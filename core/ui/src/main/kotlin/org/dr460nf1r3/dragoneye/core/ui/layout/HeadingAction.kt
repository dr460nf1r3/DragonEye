package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.button.ButtonContent
import org.dr460nf1r3.dragoneye.core.ui.button.ButtonLook
import org.dr460nf1r3.dragoneye.core.ui.button.LookButton
import org.dr460nf1r3.dragoneye.core.ui.button.intoMargin
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

private val TARGET = 48.dp

/** What the user can do with a whole section. */
@Immutable
public data class HeadingAction(
    val text: String,
    /** For TalkBack, which can read the button without its heading. */
    val description: String,
    val onClick: () -> Unit,
)

/**
 * A heading with the [action] at the end of its line. The action is quiet, because the content is more important. The
 * line is as high as the touch target of the action needs, without a part of the content below the gap.
 */
@Composable
public fun SectionHeading(
    text: String,
    action: HeadingAction,
    modifier: Modifier = Modifier,
) {
    val padding = ButtonDefaults.TextButtonContentPadding
    Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.markGap),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = TARGET - MaterialTheme.spacing.headingGap * 2),
    ) {
        SectionHeading(text, Modifier.weight(1f))
        VisibleSizes {
            LookButton(
                look =
                    ButtonLook(
                        ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    ),
                onClick = action.onClick,
                isEnabled = true,
                contentPadding = padding,
                modifier =
                    Modifier
                        .aroundLine()
                        .intoMargin(end = padding.calculateEndPadding(LocalLayoutDirection.current))
                        .semantics { contentDescription = action.description },
            ) { ButtonContent(action.text, maxLines = 1) }
        }
    }
}

// The button continues into the gaps above and below the line, so it does not move the content away.
private fun Modifier.aroundLine(): Modifier = height(0.dp).wrapContentHeight(unbounded = true)
