package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.github.takahirom.roborazzi.captureRoboImage
import org.dr460nf1r3.dragoneye.core.chart.TABLE_SCENES
import org.dr460nf1r3.dragoneye.core.chart.data.panelFields
import org.dr460nf1r3.dragoneye.core.chart.data.tableColumns
import org.dr460nf1r3.dragoneye.core.chart.format.ENGLISH_UTC
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The sheet of a row without its handle. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RowDetailsScreenshotTest(
    private val name: String,
    private val row: Int,
) {
    @Test
    @Config(qualifiers = "w400dp-h600dp-notnight")
    fun light() {
        captureRow("light")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = "w400dp-h600dp-night")
    fun dark() {
        captureRow("dark")
    }

    @Test
    @Config(qualifiers = "w400dp-h600dp-notnight", fontScale = 2f)
    fun largeText() {
        captureRow("large_text")
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-notnight")
    fun wide() {
        captureRow("wide")
    }

    @Test
    @Config(qualifiers = "de-w400dp-h600dp-notnight")
    fun german() {
        captureRow("german")
    }

    private fun captureRow(look: String) {
        val scene = TABLE_SCENES.getValue(name)
        val content = scene.panel.content as PanelContent.Table

        fun fieldsOf(frames: List<Frame>) =
            StableList(panelFields(scene.panel, scene.data.copy(frames = frames), ENGLISH_UTC))
        val frame = scene.data.frames.single()
        val columns = tableColumns(fieldsOf(listOf(frame)), frame, content.sort)
        captureRoboImage("src/test/screenshots/row_${name}_${row}_$look.png") {
            Themed {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Box(Modifier.fillMaxSize().padding(top = MaterialTheme.spacing.sheetMargin)) {
                        RowDetails(
                            row = TableRow(StableList(columns), row),
                            content = content,
                            view = TableView(window = null, touch = ANY_TOUCH, fieldsOf = ::fieldsOf),
                            onClose = {},
                        )
                    }
                }
            }
        }
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0} {1}")
        fun rows(): List<Array<Any>> =
            listOf("table_trends" to 0, "table_nested" to 0, "table_links" to 0, "table_trends" to 3)
                .map { (name, row) -> arrayOf(name, row) }
    }
}
