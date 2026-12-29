package org.dr460nf1r3.dragoneye.feature.settings.offline

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenColumn
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SavedDataScreenshotTest {
    private val left = SavedData(isOn = true, size = 3_400_000, isOldDataLeft = true)

    @Test
    @Config(qualifiers = "w400dp-h340dp-notnight-xhdpi")
    fun `data of an old login`() = capture("SavedData_left", left)

    @Test
    @Config(qualifiers = GERMAN + "w400dp-h400dp-night-xhdpi")
    fun `both problems in German`() = capture("SavedData_failed_german_dark", left.copy(hasDeletionFailed = true))

    @Test
    @Config(qualifiers = "w400dp-h760dp-notnight-xhdpi", fontScale = 2f)
    fun `large font`() = capture("SavedData_failed_large_font", left.copy(hasDeletionFailed = true))

    private fun capture(
        name: String,
        data: SavedData,
    ) = picture(name) {
        Surface { ScreenColumn(PaddingValues()) { SavedDataSwitch(data, onChange = {}, onDelete = {}) } }
    }
}
