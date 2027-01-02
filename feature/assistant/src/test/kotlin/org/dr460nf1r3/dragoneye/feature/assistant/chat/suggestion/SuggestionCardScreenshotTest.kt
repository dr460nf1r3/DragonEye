package org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.chat.NOW
import org.dr460nf1r3.dragoneye.feature.assistant.chat.suggestion
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SuggestionCardScreenshotTest {
    @Test
    @Config(qualifiers = "w400dp-h2700dp-night-xhdpi")
    fun changes() = cards("Suggestion_changes", listOf(2, 6, 9, 10).map { suggestion(ACTIONS[it]) })

    @Test
    @Config(qualifiers = "w400dp-h3800dp-night-xhdpi")
    fun states() {
        val states =
            listOf(
                SuggestionStatus.Open(isRenewed = true),
                SuggestionStatus.Open(error = StackError.Unreachable),
                SuggestionStatus.Running,
                SuggestionStatus.Failed(StackError.AnswerLost),
                SuggestionStatus.Refused(SuggestionStatus.Reason.OUTDATED),
                SuggestionStatus.Changed,
                SuggestionStatus.Dismissed,
            )
        val star = ACTIONS[8]
        val old = suggestion(star, checkedAt = NOW - Duration.ofHours(1))
        cards("Suggestion_states", states.map { suggestion(star, it) } + old)
    }

    @Test
    @Config(qualifiers = "w400dp-h1200dp-night-xhdpi")
    fun `annotations without a panel`() = cards("Suggestion_annotations", WITHOUT_PANEL.map(::suggestion))

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h1200dp-night-xhdpi")
    fun `annotations without a panel in german`() =
        cards("Suggestion_annotations_german", WITHOUT_PANEL.map(::suggestion))

    private fun cards(
        name: String,
        suggestions: List<Suggestion>,
    ) = picture(name) {
        AtTime(NOW) {
            Column(
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.cardGap),
                modifier = Modifier.padding(MaterialTheme.spacing.screenMargin),
            ) { suggestions.forEach { SuggestionCard(it, SuggestionActions()) } }
        }
    }
}
