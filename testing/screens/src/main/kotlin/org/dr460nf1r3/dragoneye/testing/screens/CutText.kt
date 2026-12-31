package org.dr460nf1r3.dragoneye.testing.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult

/** True if the [text] is on the screen and its first line ends with an ellipsis. */
fun ComposeTestRule.isCut(text: String): Boolean {
    val results = mutableListOf<TextLayoutResult>()
    val node = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
    val hasAnswer = runOnIdle { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) }
    check(hasAnswer == true) { "$text has no layout" }
    return results.single().isLineEllipsized(0)
}
