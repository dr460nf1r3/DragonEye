package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

private val LEAST = 48.dp

// Compose rounds each edge to a pixel.
private const val ROUNDING = 2f

/**
 * Each element of the screen that reacts to a tap has 48 dp in both directions. Compose adds the missing space around a
 * small element, but another element there gets the tap. An element that the window cuts off does not count. A
 * [picture] checks its content too, but not a sheet or a dialog.
 */
fun SemanticsNodeInteractionsProvider.assertTouchTargets() {
    assertNone(onAllNodes(hasClickAction()).fetchSemanticsNodes().touchProblems())
}

internal fun assertNone(problems: List<String>) {
    check(problems.isEmpty()) { problems.joinToString(separator = "\n", prefix = "Too small for a finger:\n") }
}

/** Looks at the screen when it draws, because a [picture] closes its window at the end. */
@Composable
internal fun Modifier.onTouchProblems(report: (List<String>) -> Unit): Modifier {
    val owner = (LocalView.current as RootForTest).semanticsOwner
    return drawWithContent {
        drawContent()
        val nodes = owner.getAllSemanticsNodes(mergingEnabled = true)
        report(nodes.filter { SemanticsActions.OnClick in it.config }.touchProblems())
    }
}

private fun List<SemanticsNode>.touchProblems(): List<String> =
    filterNot { it.isCutOff }.mapNotNull { it.touchProblem(this) }

private val SemanticsNode.bounds: Rect get() = Rect(positionInRoot, size.toSize())
private val SemanticsNode.isCutOff: Boolean
    get() =
        !layoutInfo.isPlaced ||
            boundsInRoot.run { width < bounds.width - ROUNDING || height < bounds.height - ROUNDING }

private fun SemanticsNode.touchProblem(others: List<SemanticsNode>): String? {
    val least = with(layoutInfo.density) { LEAST.toPx() }
    val area = bounds.grownTo(least)
    val thief = others.find { it.isNextTo(this) && it.bounds.deflate(ROUNDING).overlaps(area.deflate(ROUNDING)) }
    return when {
        touchBoundsInRoot.run { width < least - ROUNDING || height < least - ROUNDING } -> {
            "$title has ${touchBoundsInRoot.size.inDp(this)}"
        }

        thief != null -> {
            "$title with ${bounds.size.inDp(this)} is too near to ${thief.title}"
        }

        else -> {
            null
        }
    }
}

private fun Rect.grownTo(least: Float): Rect =
    Rect(center, 0f).run {
        val halfWidth = maxOf(a = this@grownTo.width, b = least) / 2
        val halfHeight = maxOf(a = this@grownTo.height, b = least) / 2
        Rect(
            left = center.x - halfWidth,
            top = center.y - halfHeight,
            right = center.x + halfWidth,
            bottom = center.y + halfHeight,
        )
    }

// One element can be in another one, or float above it, for example a button above a list or a dialog above a screen.
private fun SemanticsNode.isNextTo(other: SemanticsNode): Boolean =
    root === other.root && !bounds.deflate(ROUNDING).overlaps(other.bounds.deflate(ROUNDING))

private fun Size.inDp(node: SemanticsNode): String =
    with(node.layoutInfo.density) { "${width.toDp()} x ${height.toDp()}" }

private val SemanticsNode.title: String
    get() =
        listOfNotNull(
            config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
            config.getOrNull(SemanticsProperties.Text)?.joinToString(),
            config.getOrNull(SemanticsActions.OnClick)?.label,
        ).firstOrNull { it.isNotBlank() } ?: "An element without a name"
