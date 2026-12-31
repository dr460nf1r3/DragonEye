package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.awaitCancellation
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot.Omission
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.dashboards.NOW
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE
import org.dr460nf1r3.dragoneye.feature.dashboards.STORAGE_CONTENT
import org.dr460nf1r3.dragoneye.feature.dashboards.dashboard
import org.dr460nf1r3.dragoneye.feature.dashboards.open.PanelResult
import org.dr460nf1r3.dragoneye.feature.dashboards.snapshot
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSharedFiles
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.screens.AtTime
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.dr460nf1r3.dragoneye.testing.screens.waitForDrawn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The calculations run on their own thread, as on a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp")
class PanelShareTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val files = FakeSharedFiles()

    @Test
    fun `the file of a table has the order of the user and the time of the data in its name`() {
        show(STORAGE_CONTENT)
        compose.onNodeWithText("Used").performClick()
        share("Share as CSV")

        val (name, content) = files.saved.entries.single()
        assertEquals("Disks_2026-03-10_12-00.csv", name)
        assertEquals(
            listOf("\uFEFFServer,Mount,Used,Free", "db-2,/var/lib,31,69", "backup,/srv,48,1900"),
            content
                .decodeToString()
                .lines()
                .map { it.trim() }
                .take(3),
        )
        assertEquals("text/csv", sentType())
    }

    @Test
    fun `the image has all rows of a table that the screen has no space for`() {
        show(STORAGE_CONTENT)
        share("Share as image")

        val image =
            files.saved.getValue("Disks_2026-03-10_12-00.png").let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        assertTrue("${image.width}", image.width >= 1_200)
        assertEquals("image/png", sentType())
    }

    @Test
    fun `a full disk is on the screen`() {
        files.error = StackError.StorageFailed
        show(STORAGE_CONTENT)
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Share as CSV").performClick()

        compose.onNodeWithText("Nothing was shared", substring = true).assertIsDisplayed()
        assertEquals(null, shadowOf(compose.activity).nextStartedActivity)
    }

    @Test
    fun `the filters open one time while the image is prepared`() {
        show(STORAGE_CONTENT, onSave = { awaitCancellation() })
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText("Share as image").performClick()
        compose.onNodeWithContentDescription("Filter the table").performClick()

        compose.onAllNodesWithText("Search in all columns").assertCountEquals(1)
    }

    @Test
    fun `what the phone does not keep cannot be shared`() {
        val hidden = snapshot(dashboard()).copy(omitted = mapOf(STORAGE.key to Omission.CONFIDENTIAL))
        val states = listOf(STORAGE_CONTENT.copy(snapshot = hidden), STORAGE_CONTENT.copy(result = PanelResult()))

        assertEquals(listOf(emptyList<PanelShare>(), emptyList()), states.map { it.shares })
    }

    private fun share(entry: String) {
        compose.onNodeWithContentDescription("More").performClick()
        compose.onNodeWithText(entry).performClick()
        compose.waitForDrawn("Nothing was saved") { files.saved.isNotEmpty() }
        compose.waitForIdle()
    }

    private fun sentType(): String? {
        val chooser = shadowOf(compose.activity).nextStartedActivity
        return chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)?.type
    }

    private fun show(
        state: FullScreenPanelState.Content,
        onSave: suspend (SharedFile) -> Outcome<String> = { files.save(SAMPLE_PROFILE, it) },
    ) {
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true) {
                AtTime(NOW) {
                    FullScreenPanelScreen(state, onAction = {}, onSave = onSave)
                }
            }
        }
        compose.waitFor("There is no table") { compose.onAllNodes(hasText("Used")).fetchSemanticsNodes().isNotEmpty() }
    }
}
