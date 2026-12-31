package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * The name in the [menu] gives way to the title, and the icons always keep their size.
 *
 * The [aside] is what does not belong into the pill, because it has a container of its own or is not an action.
 */
@Composable
public fun ScreenTopBar(
    title: String?,
    modifier: Modifier = Modifier,
    scroll: BarScroll? = null,
    subtitle: String? = null,
    time: DataTime? = null,
    onBack: (() -> Unit)? = null,
    menu: BarMenu? = null,
    aside: @Composable RowScope.() -> Unit = {},
    content: @Composable RowScope.() -> Unit = {},
) {
    val gap = MaterialTheme.spacing.chipGap
    val end = remember { BarEnd() }
    BarFrame(
        title = { title?.let { BarTitle(it) } },
        subtitle = { Subtitle(subtitle, time) },
        navigationIcon = { onBack?.let { BackButton(it) } },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.withGapBefore(gap),
                content = aside,
            )
            menu?.let { choice ->
                val space = titleSpace(title.orEmpty(), hasBack = onBack != null)
                MenuPill(choice, end, Modifier.weight(1f, fill = false).leaving(space).withGapBefore(gap))
            }
            ActionPill(with(end) { Modifier.withGapBefore(gap).asLast() }, content)
        },
        scroll = scroll,
        modifier = modifier,
    )
}

/** What all bars at the top of a screen share, so one can replace another one and nothing moves. */
@Composable
internal fun BarFrame(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    scroll: BarScroll?,
    modifier: Modifier = Modifier,
    subtitle: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = title,
        subtitle = subtitle,
        navigationIcon = navigationIcon,
        actions = actions,
        expandedHeight = barHeight(),
        colors = barColors(scroll),
        scrollBehavior = scroll?.behavior,
        contentPadding = barPadding(),
        modifier = modifier,
    )
}

// Material gets the same colour for both of its states and only animates the change.
@Composable
private fun barColors(scroll: BarScroll?): TopAppBarColors {
    val colors = TopAppBarDefaults.topAppBarColors()
    val color = if (scroll?.isOverContent == true) colors.scrolledContainerColor else colors.containerColor
    return colors.copy(containerColor = color, scrolledContainerColor = color)
}

// A long name first gets smaller, so more of it is visible, and only then ends with an ellipsis.
@Composable
internal fun BarTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier.semantics { heading() },
    )
}

// The bar measures its actions first and gives them its whole width, so they must know what the smallest title and the
// margins need.
@Composable
internal fun titleSpace(
    title: String,
    hasBack: Boolean,
): Dp {
    val type = MaterialTheme.typography
    val measurer = rememberTextMeasurer()
    val style = type.screenTitle.copy(fontSize = type.titleLarge.fontSize)
    val width = remember(measurer, title, style) { measurer.measure(title, style, maxLines = 1).size.width }
    val start = if (hasBack) LocalMinimumInteractiveComponentSize.current else 0.dp
    return with(LocalDensity.current) { width.toDp() } + start + MaterialTheme.spacing.screenMargin * 2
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

/** The container of the actions. Without one the row is empty, and a surface of this size is not visible. */
@Composable
internal fun ActionPill(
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
