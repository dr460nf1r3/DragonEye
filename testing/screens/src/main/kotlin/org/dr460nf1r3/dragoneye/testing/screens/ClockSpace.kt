package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider

/** The time in each image of the watch. */
const val WATCH_CLOCK = "12:00"

private val IsText =
    SemanticsMatcher("is a text") { node -> !node.said.isNullOrBlank() }

/**
 * No text is in the space of the clock at the upper edge. With [isShown], the screen must have the clock.
 */
fun SemanticsNodeInteractionsProvider.assertFreeClock(isShown: Boolean) {
    val (clocks, texts) =
        onAllNodes(IsText, useUnmergedTree = true).fetchSemanticsNodes().partition { it.said == WATCH_CLOCK }
    check(!isShown || clocks.isNotEmpty()) { "The screen has no clock" }
    clocks.forEach { clock ->
        val covered = texts.filter { it.boundsInRoot.overlaps(clock.boundsInRoot) }.map { it.said }
        check(covered.isEmpty()) { "The clock ${clock.boundsInRoot} covers $covered" }
    }
}

private val SemanticsNode.said: String?
    get() =
        config.getOrNull(SemanticsProperties.Text)?.joinToString()
            ?: config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
