package org.dr460nf1r3.dragoneye.feature.settings.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class OnboardingPageTest {
    @get:Rule
    val compose = createComposeRule()

    /** Otherwise the user would answer a question that is not on the screen. */
    @Test
    @Config(qualifiers = "w640dp-h360dp-land", fontScale = 1.5f)
    fun `a low window hides no part of the question`() {
        compose.setContent { UpdateQuestionScreen(onBack = {}, onChoose = {}) }

        compose.onNodeWithText("GitHub sees your IP address", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Not now").performScrollTo().assertIsDisplayed()
    }
}
