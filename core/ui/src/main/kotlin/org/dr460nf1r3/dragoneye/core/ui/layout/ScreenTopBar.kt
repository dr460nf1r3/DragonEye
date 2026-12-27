package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

// The space that Material puts next to the title.
private val TITLE_INSET = 16.dp

/** The bar of a screen with one list or form. The title starts where the content does. The [content] is the actions. */
@Composable
public fun ScreenTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    MediumFlexibleTopAppBar(
        title = { Text(title) },
        subtitle = subtitle?.let { { Text(it) } },
        navigationIcon = { onBack?.let { BackButton(it) } },
        actions = content,
        windowInsets = topBarInsets(),
        scrollBehavior = scrollBehavior,
        modifier = modifier,
    )
}

/** The bar of a screen whose own content has the title or needs the height. */
@Composable
public fun SmallTopBar(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
    title: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = title,
        navigationIcon = { onBack?.let { BackButton(it) } },
        actions = actions,
        windowInsets = topBarInsets(),
        scrollBehavior = scrollBehavior,
        modifier = modifier,
    )
}

@Composable
private fun topBarInsets(): WindowInsets {
    val rest = MaterialTheme.spacing.screenMargin - TITLE_INSET
    return TopAppBarDefaults.windowInsets.add(WindowInsets(left = rest, right = rest))
}
