package org.dr460nf1r3.dragoneye.core.ui.dialog

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class DialogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun deletion() = compose.windowPicture("Dialog_deletion") { Deletion() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun deletionDark() = compose.windowPicture("Dialog_deletion_dark") { Deletion() }

    @Test
    @Config(fontScale = 2f)
    fun deletionInLargeFont() = compose.windowPicture("Dialog_deletion_large_font") { Deletion() }

    @Test
    fun question() = compose.windowPicture("Dialog_question") { Question() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun questionDark() = compose.windowPicture("Dialog_question_dark") { Question() }
}
