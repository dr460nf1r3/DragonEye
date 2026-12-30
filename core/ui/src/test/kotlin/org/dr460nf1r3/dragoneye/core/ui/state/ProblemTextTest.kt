package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val Says = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
private val IsPolite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

@RunWith(RobolectricTestRunner::class)
class ProblemTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun show() {
        compose.setContent { Themed { ProblemText(R.string.ui_matcher_no_label) } }
    }

    @Test
    fun `a screen reader says a new error without a touch`() {
        compose.onNodeWithText("label", substring = true, ignoreCase = true).assert(IsPolite)
    }

    @Test
    fun `a screen reader reads the text and not the mark`() {
        compose.onAllNodes(Says, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodes(IsPolite).assertCountEquals(1)
        compose.onNode(IsPolite).assert(hasText("label", substring = true, ignoreCase = true))
    }
}
