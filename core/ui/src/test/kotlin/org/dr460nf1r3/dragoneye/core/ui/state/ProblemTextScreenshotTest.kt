package org.dr460nf1r3.dragoneye.core.ui.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class ProblemTextScreenshotTest {
    @Test
    fun light() = picture("Errors_light") { BothLooks() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Errors_dark") { BothLooks() }

    @Test
    @Config(fontScale = 2f)
    fun largeFont() = picture("Errors_large_font") { BothLooks() }
}

@Composable
private fun BothLooks() {
    val spacing = MaterialTheme.spacing
    Column(Modifier.padding(spacing.screenMargin), Arrangement.spacedBy(spacing.partGap)) {
        NoticeCard(
            severity = Severity.CRITICAL,
            title = "Evaluation failed",
            explanation = "vector contains metrics with the same labelset",
        )
        ProblemText("The end is before the start.")
        ProblemText("Nothing is saved yet, because this phone has no screen lock. Set one in the settings of Android.")
    }
}
