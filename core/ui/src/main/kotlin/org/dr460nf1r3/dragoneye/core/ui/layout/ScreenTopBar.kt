package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.navigation.BackButton
import org.dr460nf1r3.dragoneye.core.ui.state.DataAge
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.core.ui.theme.Spacing
import org.dr460nf1r3.dragoneye.core.ui.theme.screenTitle
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The bar of each screen. The title starts where the content does, and the pill with the icons of the [content] ends
 * there. The height does not depend on the subtitle, so nothing moves when the age of the data arrives. A screen whose
 * own content has the title gives null.
 *
 * The [aside] is what does not belong into the pill, because it has a container of its own or is not an action.
 */
@Composable
public fun ScreenTopBar(
    title: String?,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    subtitle: String? = null,
    time: DataTime? = null,
    onBack: (() -> Unit)? = null,
    aside: @Composable RowScope.() -> Unit = {},
    content: @Composable RowScope.() -> Unit = {},
) {
    val gap = MaterialTheme.spacing.chipGap
    TopAppBar(
        title = { title?.let { Title(it) } },
        subtitle = { Subtitle(subtitle, time) },
        navigationIcon = { onBack?.let { BackButton(it) } },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.withGapBefore(gap),
                content = aside,
            )
            ActionPill(Modifier.withGapBefore(gap), content)
        },
        expandedHeight = barHeight(),
        scrollBehavior = scrollBehavior,
        contentPadding = barPadding(),
        modifier = modifier,
    )
}

// A long name first gets smaller, so more of it is visible, and only then ends with an ellipsis.
@Composable
private fun Title(text: String) {
    val style = MaterialTheme.typography.screenTitle
    Text(
        text = text,
        style = style,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = MaterialTheme.typography.titleLarge.fontSize,
                maxFontSize = style.fontSize,
            ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Subtitle(
    text: String?,
    time: DataTime?,
) {
    Row {
        text?.let { name ->
            Text(
                text = if (time == null) name else stringResource(R.string.ui_before_age, name),
                modifier = Modifier.weight(1f, fill = false),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
        }
        time?.let { DataAge(it, isShort = true, maxLines = 1) }
    }
}

// Without an action the row is empty, and a surface of this size is not visible.
@Composable
private fun ActionPill(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

// An arrangement would also have a gap next to an element without a size.
private fun Modifier.withGapBefore(gap: Dp): Modifier =
    layout { measurable, constraints ->
        val space = gap.roundToPx()
        val element = measurable.measure(constraints.offset(horizontal = -space))
        val before = if (element.width == 0) 0 else space
        layout(width = before + element.width, height = element.height) { element.placeRelative(x = before, y = 0) }
    }

// Material starts the title at the margin of a small window, and ends the actions near the edge.
@Composable
@ReadOnlyComposable
private fun barPadding(): PaddingValues {
    val spacing = MaterialTheme.spacing
    return PaddingValues(
        start = spacing.screenMargin - Spacing.Compact.screenMargin,
        end = spacing.screenMargin - spacing.barInset,
    )
}

// Both lines fit with each font size.
@Composable
@ReadOnlyComposable
private fun barHeight(): Dp {
    val type = MaterialTheme.typography
    val lines = with(LocalDensity.current) { lineOf(type.screenTitle) + lineOf(type.labelMedium) }
    return maxOf(a = TopAppBarDefaults.TopAppBarExpandedHeight, b = lines + MaterialTheme.spacing.itemGap)
}

// Android enlarges a small font more than a large one, and Compose keeps the ratio of the line to its font.
private fun Density.lineOf(style: TextStyle): Dp =
    style.fontSize.toDp() * (style.lineHeight.value / style.fontSize.value)
