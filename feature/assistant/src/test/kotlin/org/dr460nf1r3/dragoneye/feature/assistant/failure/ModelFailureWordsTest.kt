package org.dr460nf1r3.dragoneye.feature.assistant.failure

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ModelFailureWordsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `each failure has its own words`() {
        val failures = failures(message = null) + ModelFailure.LimitReached(retryAfterSeconds = null)
        val titles = mutableListOf<String>()
        val explanations = mutableListOf<String>()
        compose.setContent {
            failures.forEach { failure ->
                titles += stringResource(failure.title)
                explanations += failure.explanation()
            }
        }
        compose.waitForIdle()

        assertEquals(failures.size - 1, titles.distinct().size)
        assertEquals(failures.size, explanations.distinct().size)
    }

    @Test
    fun `the words of the server follow the advice`() {
        var text = ""
        compose.setContent { text = ModelFailure.NotFound("No model\u202E here").explanation() }
        compose.waitForIdle()

        assertTrue(text, text.startsWith("Check the name of the model"))
        assertTrue(text, "The server says: No model" in text)
        assertTrue(text, '\u202E' !in text)
    }
}
