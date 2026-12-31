package org.dr460nf1r3.dragoneye.core.ui.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.TextStyle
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
import org.dr460nf1r3.dragoneye.core.ui.theme.isFontLarge
import org.dr460nf1r3.dragoneye.core.ui.theme.screenTitle
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing

/**
 * The bar of each screen. The title starts where the content does, and the pill with the icons of the [actions] ends
 * there. The icon of the assistant is in the pill too, if [LocalAssistant] has one. The height does not depend on the
 * subtitle, so nothing moves when the age of the data arrives. A screen whose own content has the title gives null.
 *
 * The name in the [menu] gives way to the title. The icons always keep their size, and the ones that [BarSpace] has no
 * place for are in the menu of the actions.
 *
 * The [content] is what does not belong into the pill, because it has a container of its own or is not an action.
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
    actions: BarActions = BarActions(),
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
                content = content,
            )
            val margins = titleMargins(hasBack = onBack != null)
            val titleWidth = smallestTitle(title.orEmpty())
            menu?.let { choice ->
                val pill = Modifier.weight(1f, fill = false).leaving(titleWidth + margins).withGapBefore(gap)
                MenuPill(choice, end, pill)
            }
            val taken = margins + if (menu == null) 0.dp else smallestMenuPill() + gap
            FittingIcons(
                actions = actions,
                hasBarMenu = menu != null,
                titleWidth = titleWidth,
                taken = taken,
                modifier = with(end) { Modifier.withGapBefore(gap).asLast() },
            )
        },
        scroll = scroll,
        modifier = modifier,
    )
}

// With the normal font the icons stay, and a title that is too long is cut. The taken width is neither for the title
// nor for an icon.
@Composable
private fun FittingIcons(
    actions: BarActions,
    hasBarMenu: Boolean,
    titleWidth: Dp,
    taken: Dp,
    modifier: Modifier = Modifier,
) {
    val onOpenAssistant = LocalAssistant.current
    val assistant = if (onOpenAssistant == null) 0 else 1
    val icon = LocalMinimumInteractiveComponentSize.current
    val limit = actions.limit(hasBarMenu = hasBarMenu, hasAssistant = onOpenAssistant != null)
    if (isFontLarge) {
        BoxWithConstraints(modifier) {
            val space = BarSpace(width = maxWidth - taken, title = titleWidth, icon = icon)
            val shown = space.icons(limit) { icons -> assistant + if (actions.hasMenu(icons)) 1 else 0 }
            ActionPill { BarIcons(actions, shown, onOpenAssistant) }
        }
    } else {
        ActionPill(modifier) { BarIcons(actions, limit, onOpenAssistant) }
    }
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
