package org.dr460nf1r3.dragoneye.core.ui.choice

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
class ListRowScreenshotTest {
    @Test
    fun light() = picture("Rows_light") { RowSample() }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun dark() = picture("Rows_dark") { RowSample() }
}
