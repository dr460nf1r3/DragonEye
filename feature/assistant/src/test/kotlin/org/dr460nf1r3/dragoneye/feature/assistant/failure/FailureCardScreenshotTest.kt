package org.dr460nf1r3.dragoneye.feature.assistant.failure

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// High enough for all cards, because a picture does not scroll.
private const val TALL_DARK = "w400dp-h1850dp-night-xhdpi"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FailureCardScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = TALL_DARK)
    fun dark() = cards("Failures_dark")

    @Test
    @DocumentationImage
    @Config(qualifiers = GERMAN + TALL_DARK)
    fun german() = cards("Failures_german")

    private fun cards(name: String) =
        picture(name) {
            val spacing = MaterialTheme.spacing
            Column(
                verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
                modifier = Modifier.padding(spacing.screenMargin),
            ) { failures(message = "overloaded").forEach { FailureCard(it) } }
        }
}
