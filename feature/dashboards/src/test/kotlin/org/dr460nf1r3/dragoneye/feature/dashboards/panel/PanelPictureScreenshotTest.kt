package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.ui.state.DataTime
import org.dr460nf1r3.dragoneye.feature.dashboards.CHECKS
import org.dr460nf1r3.dragoneye.feature.dashboards.CHECK_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.CPU_CHART
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE
import org.dr460nf1r3.dragoneye.feature.dashboards.DISK_USE_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.HOST_LOAD
import org.dr460nf1r3.dragoneye.feature.dashboards.HOST_LOAD_RESULT
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.RANGE
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE_CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.data
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.ready
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSharedFiles
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.filePicture
import org.dr460nf1r3.dragoneye.testing.screens.waitForDrawn
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

private val CHART =
    STORAGE_CONTENT.copy(panel = CPU_CHART, result = PanelResult(ready()), viewport = RANGE)

private val MANY_SERIES =
    CHART.copy(
        result =
            PanelResult(
                ready().copy(
                    data =
                        PanelData(
                            frames =
                                (1..24).flatMap { host ->
                                    data("node_cpu_seconds, web-$host.example.org:9100, mode system", 20.0 + 3 * host)
                                        .frames
                                },
                            errors = emptyMap(),
                        ),
                ),
            ),
    )

/** The image that another app gets, and the menu that leads to it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class PanelPictureScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val files = FakeSharedFiles()

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun chart() = shared("Shared_chart", CHART)

    @Test
    fun longLegend() = shared("Shared_long_legend_light", MANY_SERIES)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun longLegendDark() = shared("Shared_long_legend", MANY_SERIES)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun table() = shared("Shared_table", STORAGE_CONTENT, entry = "Share as image")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun tableWithoutMatch() =
        shared("Shared_table_no_match", STORAGE_CONTENT, entry = "Share as image") {
            press("Filter the table")
            compose.onNodeWithText("Search in all columns").performTextInput("mail")
            press("Close")
        }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun pie() = shared("Shared_pie", CHART.copy(panel = DISK_USE, result = DISK_USE_RESULT))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun bars() = shared("Shared_bars", CHART.copy(panel = HOST_LOAD, result = HOST_LOAD_RESULT))

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun timeline() = shared("Shared_timeline", CHART.copy(panel = CHECKS, result = CHECK_RESULT))

    @Test
    @Config(qualifiers = GERMAN + PHONE, fontScale = 2f)
    fun keptTableGerman() {
        val readAt = NOW - Duration.ofDays(2)
        val answer = checkNotNull(STORAGE_CONTENT.result.answer).copy(readAt = readAt)
        shared(
            name = "Shared_table_kept_german",
            state =
                STORAGE_CONTENT.copy(
                    result = PanelResult(answer),
                    time = DataTime(readAt, isOutdated = true),
                ),
            entry = "Als Bild teilen",
            menu = "Mehr",
        )
    }

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun menu() = menu("Shared_menu")

    @Test
    fun menuLight() = menu("Shared_menu_light")

    private fun menu(name: String) {
        show(STORAGE_CONTENT)
        press("More")
        compose.windowPicture(name)
    }

    private fun shared(
        name: String,
        state: FullScreenPanelState.Content,
        entry: String = "Share",
        menu: String = "More",
        before: () -> Unit = {},
    ) {
        show(state)
        before()
        press(menu)
        compose.onNodeWithText(entry).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForDrawn("Nothing was saved") { files.saved.isNotEmpty() }
        filePicture(name, files.saved.values.single())
    }

    private fun press(description: String) {
        compose.onNodeWithContentDescription(description).performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun show(state: FullScreenPanelState.Content) =
        compose.setContent {
            Themed {
                AtTime(NOW) {
                    FullScreenPanelScreen(state, onAction = {}, onSave = { files.save(SAMPLE_PROFILE, it) })
                }
            }
        }
}
