package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.R

/**
 * Opens the assistant, or null while the active profile has none. `app` provides it around the screens, and each
 * [ScreenTopBar] shows its icon. A bar has at most three icons and the menu, so a screen that has three without the
 * assistant moves its least used one into the menu while this is not null.
 */
public val LocalAssistant: ProvidableCompositionLocal<(() -> Unit)?> = compositionLocalOf { null }

private data object OverflowMenuPlace

/** Tells the pill of a bar which element is its last one. */
internal fun Modifier.asOverflowMenu(): Modifier = layoutId(OverflowMenuPlace)

/** The [content] of a bar, with the icon of the assistant after them and before their menu. */
@Composable
internal fun RowScope.WithAssistant(content: @Composable RowScope.() -> Unit) {
    val onOpen = LocalAssistant.current
    val row = this
    Layout(
        content = {
            row.content()
            onOpen?.let { AssistantButton(it) }
        },
    ) { measurables, constraints ->
        val (menu, icons) = measurables.partition { it.layoutId == OverflowMenuPlace }
        val placed = (icons + menu).map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val height = placed.maxOfOrNull { it.height } ?: 0
        layout(width = placed.sumOf { it.width }, height = height) {
            var x = 0
            placed.forEach { element ->
                element.placeRelative(x = x, y = (height - element.height) / 2)
                x += element.width
            }
        }
    }
}

@Composable
private fun AssistantButton(onOpen: () -> Unit) {
    IconButton(onOpen) {
        Icon(
            painter = painterResource(R.drawable.ui_eye),
            contentDescription = stringResource(R.string.ui_assistant),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
