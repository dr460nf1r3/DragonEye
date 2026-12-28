package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class HardcodedSpacingTest {
    private val rule = HardcodedSpacing(Config.empty)

    @Test
    fun `finds a gap or a margin with its own value`() {
        rule.assertFinds(
            "val margin = Modifier.padding(16.dp)",
            "val margin = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)",
            "val margin = PaddingValues(horizontal = 16.dp)",
            "val row = Arrangement.spacedBy(8.dp)",
            "val row = Arrangement.spacedBy(space = 8.dp, alignment = Alignment.End)",
            "val shifted = Modifier.offset(x = 4.dp)",
            "val shifted = Modifier.offset(y = -4.dp)",
            "val margin = Modifier.padding(Dp(16f))",
            correction = "Use MaterialTheme.spacing.",
        )
    }

    @Test
    fun `finds a value inside a calculation once`() {
        rule.assertFinds(
            "val margin = Modifier.padding(bottom = insets.calculateBottomPadding() + 16.dp)",
            "val row = Arrangement.spacedBy(if (isLarge) 16.dp else 8.dp)",
            "val margin = Modifier.padding(PaddingValues(16.dp))",
            correction = "Use MaterialTheme.spacing.",
        )
    }

    @Test
    fun `finds the size of an empty space`() {
        rule.assertFinds(
            "fun gap() = Spacer(Modifier.width(8.dp))",
            "fun gap() = Spacer(modifier = Modifier.height(24.dp))",
            "fun gap() = Spacer(Modifier.padding(8.dp))",
            correction = "Use MaterialTheme.spacing.",
        )
    }

    @Test
    fun `finds a component parameter for a gap`() {
        rule.assertFinds(
            "fun grid() = LazyVerticalStaggeredGrid(columns, verticalItemSpacing = 12.dp)",
            "fun button() = Button(onClick, contentPadding = bottom + 16.dp)",
            correction = "Use MaterialTheme.spacing.",
        )
    }

    @Test
    fun `finds a value that hides behind a name`() {
        rule.assertFinds(
            "private val GAP = 12.dp\nval row = Arrangement.spacedBy(GAP)",
            "val margin = Modifier.padding(end = MARGIN)\nprivate val MARGIN = 16.dp",
            correction = "Use MaterialTheme.spacing.",
        )
    }

    @Test
    fun `names the role that has the value`() {
        rule.assertFinds("val margin = Modifier.padding(24.dp)", correction = "sectionGap")
        rule.assertFinds("val row = Arrangement.spacedBy(8.dp)", correction = "chipGap")
        rule.assertFinds("val row = Arrangement.spacedBy(2.dp)", correction = "ListItemDefaults.SegmentedGap")
        rule.assertFinds("val row = Arrangement.spacedBy(10.dp)", correction = "nearest role")
    }

    @Test
    fun `accepts a role and a value of a component`() {
        rule.assertAccepts(
            "val margin = Modifier.padding(MaterialTheme.spacing.cardPadding)",
            "val row = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)",
            "val margin = Modifier.padding(bottom = insets.calculateBottomPadding() + spacing.screenMargin)",
            "val margin = PaddingValues(bottom = 0.dp)",
            "fun gap() = Spacer(Modifier.width(MaterialTheme.spacing.iconGap))",
            "fun gap() = Spacer(Modifier.weight(1f))",
        )
    }

    @Test
    fun `accepts the size of an icon, a stroke, a component and a drawing`() {
        rule.assertAccepts(
            "val icon = Modifier.size(24.dp)",
            "val field = Modifier.widthIn(max = 720.dp).heightIn(min = 48.dp)",
            "val border = BorderStroke(width = 1.dp, color = color)",
            "val shape = RoundedCornerShape(12.dp)",
            "private val LINE = 2.dp\nfun DrawScope.line() = drawLine(color, start, end, strokeWidth = LINE.toPx())",
            "fun card() = Surface(Modifier.padding(margin).size(40.dp))",
        )
    }

    /** The content of a component is not its padding, although it is an argument too. */
    @Test
    fun `accepts a size in the content of a component with padding`() {
        rule.assertAccepts("fun list() = LazyColumn(contentPadding = margin, content = { Mark(size = 24.dp) })")
    }
}
