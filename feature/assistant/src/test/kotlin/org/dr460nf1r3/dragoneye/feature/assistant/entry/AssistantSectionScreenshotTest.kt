package org.dr460nf1r3.dragoneye.feature.assistant.entry

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.feature.assistant.LOCAL
import org.dr460nf1r3.dragoneye.feature.assistant.name
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AssistantSectionScreenshotTest {
    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h360dp-night-xhdpi")
    fun `off and on`() =
        picture("Entry_dark") {
            Column(Modifier.padding(horizontal = MaterialTheme.spacing.screenMargin)) {
                AssistantSection(AssistantEntry(profile = "Home", model = null), onOpen = {})
                AssistantSection(AssistantEntry(profile = "Work", model = LOCAL.name()), onOpen = {})
            }
        }
}
